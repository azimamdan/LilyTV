#!/usr/bin/env python3
"""Turns off unwanted apps on a Google TV, and restores them. README.md is the guide."""
import argparse
import hashlib
import ipaddress
import json
import os
import re
import secrets
import shutil
import subprocess
import sys
import time
from collections import namedtuple
from pathlib import Path

VERSION = "1.0.0"
HERE = Path(__file__).resolve().parent
# The tests set this to 0, so that they do not wait for a simulated TV.
PACE = float(os.environ.get("LILYTV_DEBLOAT_PACE", "1"))

# Makes it slow to find a serial number from the code in a saved state.
ROUNDS = 200_000

STATES = {"0": "default", "1": "enabled", "2": "disabled", "3": "disabled-user", "4": "disabled-until-used"}
ON = ("default", "enabled")
STOCK_LAUNCHER = "com.google.android.apps.tv.launcherx"
STOCK_SETUP = "com.google.android.tungsten.setupwraith"
PROJECTIVY = "com.spocky.projengmenu"
SCREENSAVER = "com.google.android.apps.tv.dreamx"
NEEDED = {
    "Cast": "com.google.android.apps.mediashell",
    "Voice": "com.google.android.katniss",
    "Play Store": "com.android.vending",
}

# A list file can only name these packages. A new one needs a new version of this tool.
COMMON = frozenset("""
    com.google.android.feedback com.android.tv.feedbackconsent
    com.android.adservices.api com.google.android.adservices.api
    com.android.ondevicepersonalization.services com.google.android.ondevicepersonalization.services
    com.android.federatedcompute.services com.google.android.federatedcompute
    com.google.android.partnersetup com.google.android.play.games com.google.android.videos
    com.google.android.youtube.tvmusic
""".split())
ONN_4K_PRO = frozenset("""
    com.google.android.feedback com.android.tv.feedbackconsent com.android.adservices.api
    com.android.ondevicepersonalization.services com.android.federatedcompute.services
    com.google.android.partnersetup com.google.android.play.games com.google.android.youtube.tvmusic
    com.netflix.ninja com.netflix.tokenmanager com.google.android.youtube.tv
    com.google.android.syncadapters.calendar com.google.android.apps.tv.dreamx
    com.google.android.marvin.talkback com.android.printspooler
""".split())

# Refused always, also if one of the two sets above gets a wrong name.
PROTECTED = frozenset("""
    android com.android.vending com.google.android.gms com.google.android.gsf
    com.google.android.apps.mediashell com.google.android.katniss com.google.android.tv.remote.service
    com.google.android.inputmethod.latin com.google.android.apps.tv.launcherx com.google.android.tvlauncher
    com.google.android.tungsten.setupwraith com.spocky.projengmenu com.android.tv.settings com.android.settings
    com.android.systemui com.android.shell com.android.permissioncontroller com.google.android.permissioncontroller
    com.android.packageinstaller com.google.android.packageinstaller com.android.providers.tv
    com.android.webview com.google.android.webview com.google.android.configupdater
    com.google.android.tv.dfuservice com.google.android.tv.axel
    io.github.azimamdan.lilytv io.github.azimamdan.lilytv.test
""".split())
PROTECTED_PARTS = re.compile(
    r"com\.droidlogic(\..+)?|com\.(gretzky|onn|amlogic)\..+|com\.(google\.)?android\.ext\..+"
    r"|com\.android\.(providers|networkstack)(\..+)?|(.+\.)?overlay(\..+)?")

PACKAGE = re.compile(r"[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+")
CHOICE = re.compile(rf"#\s*({PACKAGE.pattern})\s*(?:#\s*(.*))?")
COMPONENT = re.compile(rf"({PACKAGE.pattern})/[\w.$]+")

Model = namedtuple("Model", "title file allowed tested")
Entry = namedtuple("Entry", "group package note choice")
ONN_MODEL = Model("onn. 4K Pro, first generation", "onn-4k-pro-gen1.txt", ONN_4K_PRO, True)
COMMON_MODEL = Model("Common list for Google TV", "google-tv-common.txt", COMMON, False)


class Stop(Exception):
    """The tool cannot continue. The message is for the person."""


class WrongAddress(Stop):
    """The person typed something that is not an address."""


class Lost(Stop):
    """The TV does not answer."""

    def __init__(self):
        super().__init__("The connection to the TV stopped.\n"
                         "Make sure that the TV is on, then start the same command again. The tool knows what is done.")


def wait(seconds):
    time.sleep(seconds * PACE)


def ask(question):
    try:
        return input(question + " ").strip()
    except EOFError:
        raise Stop("\nNo answer. The tool stops here.") from None


def ask_yes(question):
    return ask(f'{question} Type "yes" to do this:').lower() == "yes"


def choose(question, answers):
    while True:
        answer = ask(f"{question} ({' / '.join(answers)})").lower()
        if answer in answers:
            return answer
        print(f"Type one of these: {', '.join(answers)}")


def checked(package):
    """Every package name goes through here before it goes into a command for the TV."""
    if not PACKAGE.fullmatch(package):
        raise Stop(f"This is not a correct package name: {package!r}")
    return package


def is_protected(package):
    return package in PROTECTED or PROTECTED_PARTS.fullmatch(package) is not None


class Adb:
    def __init__(self, path):
        found = path or os.environ.get("ADB") or shutil.which("adb")
        if not found:
            raise Stop("The adb program is not on this computer, or the tool cannot find it.\n"
                       "Get it here: https://developer.android.com/tools/releases/platform-tools\n"
                       "Then start the tool with --adb and the path of the adb program.")
        # The simulated adb of the tests is a Python file, and Windows cannot start that directly.
        self.command = [sys.executable, found] if found.endswith(".py") else [found]

    def run(self, *args, timeout=60):
        try:
            # Without DEVNULL, "adb shell" takes the answers that the person types.
            return subprocess.run([*self.command, *args], stdin=subprocess.DEVNULL, capture_output=True,
                                  encoding="utf-8", errors="replace", timeout=timeout)
        except subprocess.TimeoutExpired:
            return None
        except OSError as error:
            raise Stop(f"The adb program does not start: {error}") from None

    def devices(self):
        result = self.run("devices")
        if result is None or result.returncode:
            raise Stop("The adb program does not answer. " + (result.stderr.strip() if result else ""))
        rows = [line.split("\t") for line in result.stdout.splitlines() if "\t" in line]
        return {row[0]: row[1].strip() for row in rows}

    def connect(self, address):
        self.run("connect", address, timeout=15)


class Tv:
    def __init__(self, adb, serial):
        self.adb = adb
        self.serial = serial

    def shell(self, *commands):
        """Gives the text of each command. The mark after each one proves that it was complete."""
        result = self.adb.run("-s", self.serial, "shell", "; ".join(f"{command}; echo exit=$?" for command in commands))
        text = result.stdout.replace("\r", "") if result else ""
        parts = re.split(r"^exit=\d+\n", text, flags=re.M)
        if len(parts) != len(commands) + 1:
            raise Lost()
        return [part.strip() for part in parts[:-1]]

    def props(self, *names):
        return self.shell(*(f"getprop {name}" for name in names))

    def settings(self, *names):
        values = self.shell(*(f"settings get secure {name}" for name in names))
        return ["" if value == "null" else value for value in values]

    def package_line(self, package):
        return self.find_line(package, self.shell(f"dumpsys package {checked(package)}")[0])

    @staticmethod
    def find_line(package, text):
        # The same name comes again under "Hidden system packages", so only the first one counts.
        found = re.search(rf"^  Package \[{re.escape(package)}\].*?^    User 0: ([^\n]*)", text, re.S | re.M)
        if found:
            return found[1]
        return "installed=false" if "Unable to find package" in text or f"Package [{package}]" not in text else ""

    def states(self, packages):
        """For each package one of STATES, "absent", or "unknown"."""
        packages, states = list(packages), {}
        texts = self.shell(*(f"dumpsys package {checked(package)}" for package in packages)) if packages else []
        for package, text in zip(packages, texts):
            line = self.find_line(package, text)
            found = re.search(r"\benabled=(\d)", line)
            states[package] = ("absent" if "installed=false" in line
                               else STATES.get(found[1], "unknown") if found else "unknown")
        return states

    def state(self, package):
        return self.states([package])[package]

    def turn_off(self, package, stock=False):
        """Only the command "full-home" uses stock, for the two packages of the standard home screen."""
        if is_protected(package) and not (stock and package in (STOCK_SETUP, STOCK_LAUNCHER)):
            raise Stop(f"The TV needs {package}. The tool never turns it off.")
        self.shell(f"pm disable-user --user 0 {checked(package)}")
        return self.state(package) == "disabled-user"

    def turn_on(self, package, state):
        command = {"default": "default-state", "enabled": "enable"}[state]
        self.shell(f"pm {command} --user 0 {checked(package)}")
        return self.state(package) == state

    def opens(self, intent):
        """The activity that Android opens for an intent, as package/name."""
        text = self.shell(f"cmd package resolve-activity --brief --user 0 {intent}")[0]
        last = text.splitlines()[-1].strip() if text else ""
        return last if COMPONENT.fullmatch(last) else ""

    def home(self):
        return self.opens("-a android.intent.action.MAIN -c android.intent.category.HOME")

    def services(self):
        """The accessibility services that are on."""
        enabled, names = self.settings("accessibility_enabled", "enabled_accessibility_services")
        return [name for name in names.split(":") if name] if enabled != "0" else []

    def in_use(self):
        """Packages that the TV uses now, with the reason."""
        used = {}
        enabled, selected, default, keyboard = self.settings(
            "screensaver_enabled", "screensaver_components", "screensaver_default_component", "default_input_method")
        if enabled != "0":
            used.update({name: "it is the screensaver in use. First select a different one in Settings"
                         for name in packages_of((selected or default).split(","))})
        used.update({name: "its accessibility service is in use" for name in packages_of(self.services())})
        used.update({name: "it is the keyboard in use" for name in packages_of([keyboard])})
        used.update({name: "it is the home app in use" for name in packages_of([self.home()])})
        return used

    def boot(self):
        return self.shell("cat /proc/sys/kernel/random/boot_id")[0]


def packages_of(components):
    return [name.split("/")[0].strip() for name in components if "/" in name]


# The saved state

class Saved:
    """One file for one TV. It has package names and states, but no serial number and no address."""

    def __init__(self, path, data):
        self.path = path
        self.data = data

    @staticmethod
    def scramble(device, salt):
        return hashlib.pbkdf2_hmac("sha256", device.encode(), bytes.fromhex(salt), ROUNDS).hex()

    @staticmethod
    def read(path):
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
            if data["format"] == 1 and isinstance(data["packages"], dict) and data["salt"] and data["code"]:
                for package in data["packages"]:
                    checked(package)
                return Saved(path, data)
        except (OSError, ValueError, KeyError, TypeError):
            pass
        raise Stop(f"The tool cannot read the saved state: {path}\nMove this file to a different folder, or repair it.")

    @classmethod
    def find(cls, device, path):
        """The saved state of this TV, or a new one that is not on the disk yet."""
        if path:
            if path.exists():
                saved = cls.read(path)
                if not saved.belongs_to(device):
                    raise Stop("This saved state is from a different TV. Nothing changed.")
                return saved
        else:
            folder = Path.home() / ".lilytv-debloat"
            for file in sorted(folder.glob("tv-*.json")):
                saved = cls.read(file)
                if saved.belongs_to(device):
                    return saved
            number = 1
            while (folder / f"tv-{number}.json").exists():
                number += 1
            path = folder / f"tv-{number}.json"
        salt = secrets.token_hex(16)
        return cls(path, {"format": 1, "salt": salt, "code": cls.scramble(device, salt), "packages": {}, "open": None})

    def belongs_to(self, device):
        return secrets.compare_digest(self.data["code"], self.scramble(device, self.data["salt"]))

    @property
    def packages(self):
        return self.data["packages"]

    @property
    def open(self):
        """The work that is not complete, or None."""
        return self.data["open"]

    @open.setter
    def open(self, value):
        self.data["open"] = value

    def write(self):
        self.path.parent.mkdir(parents=True, exist_ok=True)
        new = self.path.with_suffix(".new")
        with open(new, "w", encoding="utf-8") as file:
            json.dump(self.data, file, indent=2)
            file.flush()
            os.fsync(file.fileno())
        os.replace(new, self.path)

    def remember(self, package, state):
        """Keeps the first state. A later one never replaces it."""
        self.packages.setdefault(package, {"before": state, "by_tool": ""})

    def mark(self, package, by_tool):
        """by_tool is "planned" before the command, "off" after it, and "" if the tool has no part in the state."""
        self.packages[package]["by_tool"] = by_tool
        self.write()

    def turned_off(self):
        return [name for name, record in self.packages.items() if record["by_tool"]]


# The TV and its list

def find_model(tv):
    """Reads the model, and refuses a device that is not a Google TV with Android 10 or newer."""
    release, brand, device, chip, name = tv.props("ro.build.version.release", "ro.product.brand", "ro.product.device",
                                                  "ro.soc.model", "ro.product.model")
    number = int(re.match(r"\d*", release)[0] or 0)
    if "feature:android.software.leanback" not in tv.shell("pm list features")[0].splitlines():
        raise Stop("This device is not a TV. The tool is only for Google TV. Nothing changed.")
    if number < 10:
        raise Stop(f"This TV has Android {release}. The tool needs Android 10 or newer. Nothing changed.")
    onn = brand.lower() == "onn" and device == "SNA" and chip.endswith("S905X4") and number == 14
    model = ONN_MODEL if onn else COMMON_MODEL
    print(f"TV: {name}, Android {release}")
    print(f"List: {model.title}")
    if not model.tested:
        print("We have not tested this TV.")
    return model


def read_list(path, model):
    try:
        # Notepad on Windows can add a mark at the start of the file, which "utf-8-sig" removes.
        lines = path.read_text(encoding="utf-8-sig").splitlines()
    except (OSError, UnicodeError) as error:
        raise Stop(f"The tool cannot read the list: {error}") from None
    entries, group, seen = [], "Apps", set()
    for number, line in enumerate(map(str.strip, lines), 1):
        title = re.fullmatch(r"#\s*(Group \d+.*)", line)
        choice = CHOICE.fullmatch(line)
        if title:
            group = title[1]
            continue
        if choice:
            package, note = choice[1], choice[3] or ""
        elif not line or line.startswith("#"):
            continue
        else:
            package, _, note = (part.strip() for part in line.partition("#"))
        where = f"Line {number} of the list: "
        if not PACKAGE.fullmatch(package):
            raise Stop(f"{where}this is not a correct package name: {package!r}. Nothing changed.")
        if is_protected(package):
            raise Stop(f"{where}the TV needs {package}. The tool never turns it off. Nothing changed.")
        if package not in model.allowed:
            raise Stop(f"{where}this version cannot turn off {package} on this TV. Nothing changed.")
        if package in seen:
            raise Stop(f"{where}{package} is in the list two times. Nothing changed.")
        seen.add(package)
        entries.append(Entry(group, package, note, bool(choice)))
    return entries


def make_plan(tv, entries, saved):
    """Gives (entry, state, action) for each line. Only the action "turn off" changes something."""
    used, states, plan = tv.in_use(), tv.states(entry.package for entry in entries), []
    for entry in entries:
        state = states[entry.package]
        if state == "absent":
            action = "not on this TV"
        elif state == "disabled-user":
            by_tool = saved.packages.get(entry.package, {}).get("by_tool")
            action = "off, by this tool" if by_tool else "already off"
        elif state in ("disabled", "disabled-until-used"):
            action = "already off, and ADB cannot change it"
        elif state == "unknown":
            action = "stays on: the tool cannot read its state"
        elif entry.choice:
            action = "your choice, stays on"
        elif entry.package in used:
            action = f"stays on: {used[entry.package]}"
        else:
            action = "turn off"
        plan.append((entry, state, action))
    return plan


def show_plan(plan, saved, path):
    group = None
    for entry, _, action in plan:
        if entry.group != group:
            group = entry.group
            print(f"\n{group}")
        again = action == "turn off" and saved.packages.get(entry.package, {}).get("by_tool")
        print(f"  {entry.package}\n      {'on again: ' if again else ''}{action}{' | ' + entry.note if entry.note else ''}")
    print(f"\nThe tool turns off {sum(action == 'turn off' for _, _, action in plan)} apps. It deletes nothing.")
    if any(action.startswith("your choice") for _, _, action in plan):
        print(f'To turn off a choice also, remove the "#" at the start of its line in this file:\n  {path}')


# Restart and checks

def connect_again(tv):
    """Brings a network connection back. A cable connection comes back by itself."""
    if ":" in tv.serial:
        if tv.adb.devices().get(tv.serial) == "offline":
            tv.adb.run("disconnect", tv.serial)
        tv.adb.connect(tv.serial)


def restart(tv, saved):
    print("\nThe TV restarts. This can take some minutes.")
    before = tv.boot()
    # Android writes a changed state to the storage 10 seconds later, and a restart before that loses it.
    wait(15)
    tv.adb.run("-s", tv.serial, "reboot")
    while True:
        for _ in range(60):
            wait(3)
            try:
                connect_again(tv)
                if tv.boot() != before and tv.props("sys.boot_completed") == ["1"]:
                    return
            except Lost:
                continue
        print("The tool cannot find the TV. Is a question about debugging on the screen? Accept it.")
        print("With Wireless debugging, the address can change after a restart. The TV shows it in that menu.")
        address = ask("Type the new address, or press Enter to try the old one again:")
        if address:
            try:
                use_address(tv, network_address(address), saved)
            except WrongAddress as error:
                print(error)


def use_address(tv, address, saved):
    other = Tv(tv.adb, address)
    for _ in range(5):
        tv.adb.connect(address)
        try:
            if saved.belongs_to(device_id(other)):
                tv.serial = address
            else:
                print("This is a different TV. The tool does not use it.")
            return
        except Lost:
            wait(3)
    print("No TV answers at this address.")


def script_checks(tv, baseline=None):
    """Reads what the tool can test without a person. Gives the names of the checks that failed."""
    home, states = tv.home(), tv.states(NEEDED.values())
    results = {
        "Home": home == baseline["home"] if baseline else bool(home) and not home.endswith("FallbackHome"),
        "Settings": bool(tv.opens("-a android.settings.SETTINGS")),
        "Network": re.search(r"Active default network: \d", tv.shell("dumpsys connectivity")[0]) is not None,
    }
    for name, package in NEEDED.items():
        if baseline is None or package in baseline["on"]:
            results[name] = states[package] in ON + (() if baseline else ("absent",))
    if baseline and baseline["services"]:
        results["Accessibility services, for example a button app"] = set(baseline["services"]) <= set(tv.services())
    return results


def print_checks(results):
    print("\nChecks by the tool:")
    for name, passed in results.items():
        print(f"  {'good  ' if passed else 'FAILED'}  {name}")


def checks_after_restart(tv, saved):
    for _ in range(12):
        results = script_checks(tv, saved.open["baseline"])
        states = tv.states(saved.turned_off()).values()
        results["The apps stay off"] = all(state not in ON for state in states)
        if all(results.values()):
            break
        wait(5)
    print_checks(results)
    return all(results.values())


def person_checks(tv, group):
    """Asks for one check at a time. "skip" is for a function that the person does not have."""
    questions = [
        "Press Home. Does the home screen open?",
        "Open Settings. Does it open?",
        "Do all the buttons of the remote that you use still operate? Test also the volume.",
        "Open the Play Store. Does it open?",
        "Hold the microphone button and ask one question. Does the TV answer?",
        "Use the remote on your phone. Does it control the TV?",
        "Cast one video from your phone. Does it play? If YouTube is off on the TV, use a different app.",
    ]
    if tv.state("com.nuvio.tv") in ON:
        questions.append("Open Nuvio. Does it operate?")
    if group.startswith("Group 1"):
        questions.append("Start one video app. Does a video play?")
    if group.startswith("Group 3"):
        questions.append("Wait for the screensaver, or start it. Does it show?")
        questions.append("Open the menus for connections in Settings. Do they open?")
    print("\nChecks by you. Use the TV, then answer. Type skip if you do not have or use the function.")
    skipped = []
    for number, question in enumerate(questions, 1):
        answer = choose(f"{number} of {len(questions)}. {question}", ("yes", "no", "skip"))
        if answer == "no":
            return False
        if answer == "skip":
            skipped.append(question)
    if skipped:
        print("Not tested: " + " ".join(question.split(".")[0] + "." for question in skipped))
    return True


# Commands

def settle(tv, saved):
    """After a stop in the middle of a change, reads from the TV if the change was done."""
    planned = [package for package, record in saved.packages.items() if record["by_tool"] == "planned"]
    for package, state in tv.states(planned).items():
        saved.mark(package, "off" if state == "disabled-user" else "")


def tell_unfinished(saved):
    done = saved.turned_off()
    print(f"\nThe last {saved.open['command']} is not complete. Off by this tool now: {len(done)}")
    for package in done:
        print(f"  {package}")


def show(tv, saved, model, path):
    if saved.open:
        tell_unfinished(saved)
        print('Use "apply" to continue, or "restore" to go back.')
    show_plan(make_plan(tv, read_list(path, model), saved), saved, path)
    print("Nothing changed.")
    return 0


def apply(tv, saved, model, path):
    entries = read_list(path, model)
    if saved.open:
        settle(tv, saved)
        tell_unfinished(saved)
        if saved.open["command"] == "restore" or choose("Continue, or restore?", ("continue", "restore")) == "restore":
            return restore(tv, saved, model, path)
    plan = make_plan(tv, entries, saved)
    show_plan(plan, saved, path)
    todo = [entry for entry, _, action in plan if action == "turn off"]
    unfinished = saved.open and saved.open["group"]
    if not todo and not unfinished:
        saved.open = None
        if saved.path.exists():
            saved.write()
        print("There is nothing to do.")
        return 0
    print("After each group, the TV restarts, and the tool asks you to test some functions.")
    if not ask_yes("\nTurn off these apps?" if todo else "\nComplete the checks?"):
        print("Nothing changed.")
        return 1

    for entry, state, _ in plan:
        if state in STATES.values():
            saved.remember(entry.package, state)
    if not saved.open:
        on = [package for package, state in tv.states(NEEDED.values()).items() if state in ON]
        saved.open = {"command": "apply", "group": None, "packages": [],
                      "baseline": {"home": tv.home(), "services": tv.services(), "on": on}}
    saved.write()

    groups = list(dict.fromkeys(entry.group for entry in entries))
    if unfinished:
        groups = [unfinished] + [group for group in groups if group != unfinished]
    for group in groups:
        mine = [entry.package for entry in todo if entry.group == group]
        if mine or group == unfinished:
            if not apply_group(tv, saved, group, mine):
                return 1
    saved.open = None
    saved.write()
    print(f"\nComplete. Off by this tool: {len(saved.turned_off())}. Keep this file, the restore needs it:\n  {saved.path}")
    close_debugging(tv)
    return 0


def apply_group(tv, saved, group, packages):
    """Turns off one group and tests the TV. Gives False if the group had to go back."""
    now = saved.open
    if now["group"] != group:
        now.update(group=group, packages=[])
    print(f"\n{group}")
    for package in packages:
        if package not in now["packages"]:
            now["packages"].append(package)
        saved.mark(package, "planned")
        if tv.turn_off(package):
            saved.mark(package, "off")
            print(f"  off  {package}")
        else:
            now["packages"].remove(package)
            saved.mark(package, "")
            print(f"  ON   {package}: Android did not turn it off. It stays as it is.")
    if now["packages"]:
        restart(tv, saved)
        if not (checks_after_restart(tv, saved) and person_checks(tv, group)):
            print(f"\nA check failed. The tool restores this group: {group}")
            complete = put_back(tv, saved, now["packages"])
            restart(tv, saved)
            checks_after_restart(tv, saved)
            if complete:
                saved.open = None
                saved.write()
            print("\nThe tool stops here. The groups before this one stay off. Test the failed function again.")
            return False
    now.update(group=None, packages=[])
    saved.write()
    return True


def put_back(tv, saved, packages):
    """Gives each package its saved state, but only if it is still as the tool left it."""
    complete = True
    states = tv.states(packages)
    for package in packages:
        before, now = saved.packages[package]["before"], states[package]
        if now == before:
            saved.mark(package, "")
            print(f"  {before}  {package}")
        elif now != "disabled-user":
            saved.mark(package, "")
            print(f"  {now}  {package}: changed later, not by this tool. It stays as it is.")
        elif before in ON and tv.turn_on(package, before):
            saved.mark(package, "")
            print(f"  {before}  {package}")
        else:
            complete = False
            print(f"  OFF  {package}: Android did not turn it on.")
    return complete


def restore(tv, saved, model, path):
    if not saved.path.exists():
        return restore_without_file(tv, read_list(HERE / "lists" / model.file, model))
    settle(tv, saved)
    packages = saved.turned_off()
    if not packages:
        saved.open = None
        saved.write()
        print("This tool has nothing to restore on this TV.")
        return 0
    print("\nThe tool gives these apps the state from before:")
    for package in packages:
        print(f"  {package}: {saved.packages[package]['before']}")
    print("Then the TV restarts.")
    if not ask_yes("\nRestore these apps?"):
        print("Nothing changed.")
        return 1
    saved.open = {"command": "restore", "group": None, "packages": []}
    saved.write()
    complete = put_back(tv, saved, packages)
    if complete:
        saved.open = None
        saved.write()
    restart(tv, saved)
    print_checks(script_checks(tv))
    different = [f"  {package}: before {saved.packages[package]['before']}, now {state}"
                 for package, state in tv.states(saved.packages).items() if state != saved.packages[package]["before"]]
    if different:
        print("\nThese apps do not have the state from before:", *different, sep="\n")
    else:
        print(f"\nAll {len(saved.packages)} apps in the saved state have the state from before.")
    close_debugging(tv)
    return 0 if complete else 1


def restore_without_file(tv, entries):
    print("\nThere is no saved state for this TV on this computer, so the tool does not know what was off before.")
    states = tv.states(entry.package for entry in entries)
    off = [entry for entry in entries if states[entry.package] == "disabled-user"]
    if not off:
        print("All apps of the list are on, or not on this TV.")
        return 0
    print("These apps of the list are off:")
    for number, entry in enumerate(off, 1):
        print(f"  {number}. {entry.package}{' | ' + entry.note if entry.note else ''}")
    answer = ask("Type the numbers to turn on, for example 1 3. Press Enter for none:")
    numbers = re.findall(r"\d+", answer)
    if not all(1 <= int(number) <= len(off) for number in numbers):
        raise Stop("One number is not in this list. Nothing changed.")
    complete = True
    for number in dict.fromkeys(numbers):
        package = off[int(number) - 1].package
        good = tv.turn_on(package, "default")
        complete = complete and good
        print(f"  {'on ' if good else 'OFF'}  {package}{'' if good else ': Android did not turn it on.'}")
    return 0 if complete else 1


def check(tv, saved, model, path):
    if not saved.path.exists():
        print("\nThere is no saved state for this TV on this computer.")
    else:
        if saved.open:
            tell_unfinished(saved)
        again = [package for package, state in tv.states(saved.turned_off()).items() if state in ON]
        if again:
            print("\nOn again, for example after an update:", *(f"  {package}" for package in again), sep="\n")
            print('Use "apply" to turn off the apps of the list again.')
        else:
            print(f"\nAll {len(saved.turned_off())} apps that this tool turned off are still off.")
    results = script_checks(tv)
    print_checks(results)
    print("Nothing changed.")
    return 0 if all(results.values()) else 1


def close_debugging(tv):
    print("\nTurn debugging off when you do not need it. Another device in your network could use it.")
    if tv.state(STOCK_LAUNCHER) not in ON + ("absent",):
        print("Warning: the standard home screen is off. If your home app fails, debugging is the last way back.")
    print('On the TV: Settings > System > Developer options. Turn off "USB debugging" and "Wireless debugging".')
    if ask("Press Enter after you turned it off, or type skip to keep it on:").lower() == "skip":
        print("Debugging stays on.")
        return
    try:
        if ":" in tv.serial:
            tv.adb.run("disconnect", tv.serial)
            tv.adb.connect(tv.serial)
        tv.boot()
        print("Debugging is still on: the tool can connect to the TV.")
    except Lost:
        print("The tool cannot connect to the TV now. Debugging is off.")


# Connection

def device_id(tv):
    device = tv.props("ro.serialno")[0] or tv.settings("android_id")[0]
    if not device:
        raise Stop("The TV does not give a number that identifies it, so a saved state is not safe. Nothing changed.")
    return device


def network_address(text):
    host, _, port = text.strip().partition(":")
    try:
        ipaddress.IPv4Address(host)
        if not 0 < int(port or 5555) < 65536:
            raise ValueError
    except ValueError:
        raise WrongAddress("This is not a correct address. An example: 192.0.2.10 or 192.0.2.10:5555") from None
    return f"{host}:{port or 5555}"


def select_tv(adb, wanted):
    devices = adb.devices()
    if wanted and wanted not in devices:
        wanted = network_address(wanted)
    if not wanted and not devices:
        print("No TV is connected. The address is on the TV: Settings > Network & Internet > your network.")
        wanted = network_address(ask("Type the address of the TV:"))
    if not wanted and len(devices) > 1:
        names = list(devices)
        for number, serial in enumerate(names, 1):
            name = Tv(adb, serial).props("ro.product.model")[0] if devices[serial] == "device" else devices[serial]
            print(f"  {number}. {name} ({serial})")
        wanted = names[int(choose("Which TV?", [str(number) for number in range(1, len(names) + 1)])) - 1]
    wanted = wanted or next(iter(devices))
    tv = Tv(adb, wanted)
    for attempt in range(20):
        state = adb.devices().get(wanted)
        if state == "device":
            return tv
        if state == "unauthorized" and not attempt:
            print('Look at the TV. Select "Always allow from this computer", then "Allow".')
        elif state != "unauthorized":
            connect_again(tv)
            if attempt > 2:
                break
        wait(3)
    raise Stop("The tool cannot connect to the TV. Make sure that the TV is on, that debugging is on, "
               "and that you accepted this computer on the TV.")


COMMANDS = {
    "show": (show, "read the TV and show what the list would change. Changes nothing"),
    "apply": (apply, "turn off the apps of the list, one group at a time"),
    "check": (check, "read what is on again, for example after a system update. Changes nothing"),
    "restore": (restore, "give the apps the state from before"),
}


def main():
    for stream in (sys.stdout, sys.stderr):
        stream.reconfigure(errors="replace", line_buffering=True)
    parser = argparse.ArgumentParser(description="Turns off unwanted apps on a Google TV, and restores them.")
    parser.add_argument("--version", action="version", version=VERSION)
    common = argparse.ArgumentParser(add_help=False)
    common.add_argument("--tv", help="address or serial number of the TV")
    common.add_argument("--list", type=Path, help="use your own copy of the list")
    common.add_argument("--state", type=Path, help="use this file for the saved state")
    common.add_argument("--adb", help="path of the adb program")
    commands = parser.add_subparsers(dest="command", required=True, metavar="command")
    for name, (function, text) in COMMANDS.items():
        commands.add_parser(name, help=text, parents=[common]).set_defaults(run=function)
    try:
        import home
        home.add_commands(commands, common)
    except ModuleNotFoundError as error:
        # The release does not have home.py until the home commands pass their test on a TV.
        if error.name != "home":
            raise
    args = parser.parse_args()
    try:
        tv = select_tv(Adb(args.adb), args.tv)
        model = find_model(tv)
        if args.command not in COMMANDS:
            return args.run(tv, args)
        saved = Saved.find(device_id(tv), args.state)
        return args.run(tv, saved, model, args.list or HERE / "lists" / model.file)
    except Stop as stop:
        print(stop)
    except KeyboardInterrupt:
        print("\nStopped. The tool knows what is done. Start it again to continue or restore.")
    return 1


if __name__ == "__main__":
    if sys.version_info < (3, 10):
        sys.exit("This tool needs Python 3.10 or newer.")
    # home.py imports this file by name, and both must use the same classes.
    import debloat
    sys.exit(debloat.main())
