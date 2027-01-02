"""The commands "full-home" and "restore-home". They are not in a release before their test on a TV."""
import re

from debloat import (ON, PROJECTIVY, STOCK_LAUNCHER, STOCK_SETUP, Lost, Stop, ask, ask_yes, checked, choose,
                     packages_of)

LILYTV = "io.github.azimamdan.lilytv"
LILYTV_TEST = "io.github.azimamdan.lilytv.test"
HOME_INTENT = "-a android.intent.action.MAIN -c android.intent.category.HOME"
START = re.compile(r"^\s*(\d+\.\d+)\s.*?START u0 \{(.*?)\} .*?from uid (\d+)")


def home_apps(tv):
    text = tv.shell(f"cmd package query-activities --brief --user 0 {HOME_INTENT}")[0]
    lines = [line.strip() for line in text.splitlines()]
    return packages_of(line for line in lines if re.fullmatch(r"[\w.]+/[\w.$]+", line) and "FallbackHome" not in line)


def give_home(tv, package):
    tv.shell(f"cmd role add-role-holder --user 0 android.app.role.HOME {checked(package)}")
    return packages_of([tv.home()]) == [package]


def press_home(tv):
    """Asks for one short press and reads the log. Gives (app that Android opened, service that took the press).

    A command cannot do this press: Android does not show such a press to accessibility services.
    """
    services = packages_of(tv.services())
    owners = {}
    for line in tv.shell("pm list packages -U")[0].splitlines():
        found = re.fullmatch(r"package:(\S+) uid:(\d+)\S*", line)
        if found and found[1] in services:
            owners[found[2]] = found[1]
    tv.shell("am start -a android.settings.SETTINGS")
    begin = float(tv.shell("date +%s.%N")[0])
    ask("Settings is open on the TV. Press Home one time, short. Then press Enter here:")
    opened = taken = None
    for line in tv.shell("logcat -d -v epoch -s ActivityTaskManager:I")[0].splitlines():
        found = START.match(line)
        if not found or float(found[1]) < begin:
            continue
        target = re.search(r"cmp=(\S+)", found[2])
        if int(found[3]) < 10000 and "android.intent.category.HOME" in found[2] and target:
            opened = packages_of([target[1]])[0]
        taken = taken or owners.get(found[3])
    return opened, taken


def check_services(tv, lilytv):
    """Stops if an accessibility service takes the Home press.

    Android does not show which buttons a service uses. A button app can have a mapping for a long
    press only, and then a short press still goes to Android. So the tool tests the button.
    """
    services = [name for name in packages_of(tv.services()) if name != lilytv]
    if PROJECTIVY in services:
        raise Stop("The accessibility service of Projectivy takes the Home button. Turn it off first:\n"
                   "Settings > System > Accessibility > Projectivy Launcher. Nothing changed.")
    if not services:
        return
    print("\nThese accessibility services are on, and one of them could take the Home button:",
          *(f"  {name}" for name in services), sep="\n")
    opened, taken = press_home(tv)
    if taken:
        raise Stop(f"{taken} opened something after the Home press, so LilyTV would not get this button.\n"
                   "Remove its setting for a short press of Home. A setting for a long press can stay. Nothing changed.")
    if not opened:
        raise Stop("Android did not get the Home press. Possibly a service took it, or the press was too long.\n"
                   "Try again. If this comes back, remove the setting for a short press of Home. Nothing changed.")
    print("Good: a short press of Home goes to Android.")


def full_home(tv, args):
    lilytv = LILYTV_TEST if args.test_app else LILYTV
    line = tv.package_line(lilytv)
    if "installed=false" in line:
        raise Stop("LilyTV is not on this TV. Install it first. Nothing changed.")
    if "notLaunched=true" in line:
        raise Stop("LilyTV was not opened yet. Open it one time first. Nothing changed.")
    apps = home_apps(tv)
    if lilytv not in apps:
        raise Stop("This version of LilyTV cannot be the home screen. Nothing changed.")
    before = tv.states((STOCK_SETUP, STOCK_LAUNCHER))
    if before[STOCK_LAUNCHER] == "absent":
        raise Stop("This TV does not have the standard home screen of Google TV. The tool cannot change it.")
    can_come_back = before[STOCK_LAUNCHER] in (*ON, "disabled-user")
    if not can_come_back and not [name for name in apps if name not in (lilytv, STOCK_LAUNCHER)]:
        raise Stop("There is no other home screen on this TV for the way back. Install one first. Nothing changed.")
    check_services(tv, lilytv)

    print("\nThe plan:")
    for package, state in before.items():
        print(f"  {package}: {'turn off' if state in ON else 'not on this TV' if state == 'absent' else 'already off'}")
    print(f"  {lilytv}: gets the Home button\n"
          "The settings button of the remote can stop, because its panel is a part of the standard home screen.\n"
          'Then you cannot use it to open Settings if LilyTV fails. Use voice ("Open Settings") or "restore-home".\n'
          "Keep debugging on: without it, this tool cannot bring the standard home screen back.")
    if not ask_yes("\nGive LilyTV the full home screen?"):
        print("Nothing changed.")
        return 1

    old_home, changed = (packages_of([tv.home()]) or [None])[0], []
    try:
        try:
            for package, state in before.items():
                if state in ON:
                    changed.append(package)
                    if not tv.turn_off(package, stock=True):
                        raise Stop(f"Android did not turn off {package}.")
            if not give_home(tv, lilytv):
                raise Stop("Android did not give the Home button to LilyTV.")
            opened, taken = press_home(tv)
            if opened != lilytv or taken:
                raise Stop("The Home press did not open LilyTV.")
            if choose("Do you see LilyTV?", ("yes", "no")) == "no":
                raise Stop("LilyTV did not show.")
        except Lost:
            raise
        except (Stop, KeyboardInterrupt) as stop:
            print(f"\n{stop or 'Stopped.'}\nThe tool puts back what it changed.")
            put_back(tv, before, changed, old_home)
            return 1
    except Lost:
        raise Stop('The connection to the TV stopped before the work was complete.\n'
                   'Connect again, then use "restore-home" to go back, or "full-home" to try again.') from None
    print('LilyTV has the full home screen. The way back is "restore-home".')
    return 0


def put_back(tv, before, changed, old_home):
    complete = True
    for package in reversed(changed):
        good = tv.state(package) == before[package] or tv.turn_on(package, before[package])
        complete = complete and good
        print(f"  {before[package] if good else 'OFF'}  {package}")
    if old_home:
        complete = give_home(tv, old_home) and complete
    if not complete:
        print('Not everything is as before. Use "restore-home --stock".')


def restore_home(tv, args):
    stock = tv.state(STOCK_LAUNCHER)
    projectivy = tv.state(PROJECTIVY) in ON and stock not in ON and not args.stock
    if not projectivy and stock == "absent":
        raise Stop("This TV does not have the standard home screen of Google TV.")
    target = PROJECTIVY if projectivy else STOCK_LAUNCHER
    print(f"\nThe Home button goes to {'Projectivy' if projectivy else 'the standard home screen'}.")
    if not ask_yes("Do this?"):
        print("Nothing changed.")
        return 1
    if not projectivy:
        # This order matters: some TVs stop or reset with setupwraith on and launcherx off.
        for package in (STOCK_LAUNCHER, STOCK_SETUP):
            if tv.state(package) not in (*ON, "absent") and not tv.turn_on(package, "default"):
                raise Stop(f"Android did not turn on {package}.")
        if PROJECTIVY in packages_of(tv.services()):
            print("The accessibility service of Projectivy is on, and it can still take the Home button.")
    if not give_home(tv, target):
        raise Stop("Android did not change the Home button. On the TV: Settings > Apps > Default apps > Home app.")
    print("Complete. Press Home to test it.")
    return 0


def add_commands(commands, common):
    full = commands.add_parser("full-home", help="give LilyTV the full home screen", parents=[common])
    full.add_argument("--test-app", action="store_true", help="use LilyTV Test")
    full.set_defaults(run=full_home)
    back = commands.add_parser("restore-home", help="give the Home button to a different home screen", parents=[common])
    back.add_argument("--stock", action="store_true", help="use the standard home screen, also if Projectivy is there")
    back.set_defaults(run=restore_home)
