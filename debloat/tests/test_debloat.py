"""Runs the tool against a simulated TV. Looks at the commands that arrive and at the state after them."""
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path
from unittest import mock

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parent)]

import debloat
import fake_adb

TOOL = HERE.parent / "debloat.py"
LISTS = HERE.parent / "lists"
SERIAL = "192.0.2.10:5555"
CHANGE = re.compile(r"pm (disable-user|default-state|enable)|cmd role|reboot")

FEEDBACK = "com.google.android.feedback"
CONSENT = "com.android.tv.feedbackconsent"
ADS = "com.android.adservices.api"
PERSONAL = "com.android.ondevicepersonalization.services"
LEARN = "com.android.federatedcompute.services"
PARTNER = "com.google.android.partnersetup"
GAMES = "com.google.android.play.games"
DREAM = "com.google.android.apps.tv.dreamx"
TALKBACK = "com.google.android.marvin.talkback"
GROUP_1 = [FEEDBACK, CONSENT, ADS, PERSONAL, LEARN, PARTNER]

LAUNCHERX = "com.google.android.apps.tv.launcherx"
SETUP = "com.google.android.tungsten.setupwraith"
PROJECTIVY = "com.spocky.projengmenu"
LILYTV = "io.github.azimamdan.lilytv"
BUTTONS = "com.example.buttons"

# 7 checks and one video app after group 1, and 7 checks after the others.
GOOD_1, GOOD = ["yes"] * 8, ["yes"] * 7
KEEP_ADB = ["skip"]


def onn_tv():
    packages = {name: {"enabled": 0} for name in [
        *GROUP_1, GAMES, DREAM, TALKBACK, "com.google.android.youtube.tvmusic", "com.netflix.ninja",
        "com.netflix.tokenmanager", "com.google.android.youtube.tv", "com.google.android.syncadapters.calendar",
        "com.android.printspooler", "com.google.android.apps.mediashell", "com.google.android.katniss",
        "com.android.vending", "com.android.tv.settings", LAUNCHERX, SETUP, PROJECTIVY]}
    return {
        "props": {"ro.product.brand": "onn", "ro.product.device": "SNA", "ro.soc.model": "AMLS905X4",
                  "ro.build.version.release": "14", "ro.product.model": "onn. Streaming Device 4K pro",
                  "ro.serialno": "SECRET-SERIAL", "sys.boot_completed": "1"},
        "features": ["android.hardware.wifi", "android.software.leanback"],
        "settings": {"default_input_method": "com.google.android.inputmethod.latin/.LatinIME",
                     "accessibility_enabled": "0", "screensaver_enabled": "1",
                     "screensaver_components": "com.android.dreams.basic/.Colors"},
        "packages": packages,
        "homes": [f"{PROJECTIVY}/.ui.home.MainActivity", f"{LAUNCHERX}/.home.HomeActivity"],
        "role": PROJECTIVY,
        "boots": 1,
        "clock": 0,
    }


class ToolTest(unittest.TestCase):
    processes = False

    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)
        self.world = {"tvs": {SERIAL: onn_tv()}, "log": []}
        self.tv = self.world["tvs"][SERIAL]
        self.extra = []

    def run_tool(self, *args, answers=()):
        """Runs the tool one time. self.log has only the commands of this run."""
        self.world["log"] = []
        text = "".join(answer + "\n" for answer in answers)
        args = [*args, "--adb", str(HERE / "fake_adb.py"), *self.extra]
        env = {"HOME": str(self.folder), "USERPROFILE": str(self.folder)}
        status, self.out, errors = (self.in_processes if self.processes else self.in_this_process)(args, text, env)
        self.assertEqual("", errors)
        self.assertNotIn("fake adb does not know", self.out)
        self.tv = next(iter(self.world["tvs"].values()))
        self.log = self.world["log"]
        return status

    def in_processes(self, args, text, env):
        """The same as a person: the tool is a program that starts the adb program."""
        world_file = self.folder / "world.json"
        world_file.write_text(json.dumps(self.world), encoding="utf-8")
        result = subprocess.run(
            [sys.executable, str(TOOL), *args], input=text, capture_output=True, encoding="utf-8", timeout=120,
            env={**os.environ, **env, "FAKE_TV": str(world_file), "LILYTV_DEBLOAT_PACE": "0"})
        self.world = json.loads(world_file.read_text(encoding="utf-8"))
        return result.returncode, result.stdout, result.stderr

    def in_this_process(self, args, text, env):
        """Much faster: each adb command goes to the simulated TV without a new process."""
        def adb(command, stdin=None, **_):
            self.assertEqual(subprocess.DEVNULL, stdin)
            out, err = io.StringIO(), io.StringIO()
            with redirect_stdout(out), redirect_stderr(err):
                code = fake_adb.run(self.world, command[2:])
            return subprocess.CompletedProcess(command, code, out.getvalue(), err.getvalue())

        def sleep(seconds):
            for tv in self.world["tvs"].values():
                tv["clock"] += seconds

        out, err = (io.TextIOWrapper(io.BytesIO(), encoding="utf-8", newline="") for _ in range(2))
        with (mock.patch.object(debloat.subprocess, "run", adb), mock.patch.object(debloat.time, "sleep", sleep),
              mock.patch.object(debloat, "ROUNDS", 1000),
              mock.patch.dict(os.environ, env), mock.patch.object(sys, "argv", ["debloat.py", *args]),
              mock.patch.object(sys, "stdin", io.StringIO(text)), redirect_stdout(out), redirect_stderr(err)):
            status = debloat.main()
        return status, *(stream.buffer.getvalue().decode() for stream in (out, err))

    def changes(self):
        return [command for command in self.log if CHANGE.match(command)]

    def state(self, package):
        return self.tv["packages"][package]["enabled"]

    def states(self):
        return {name: package["enabled"] for name, package in self.tv["packages"].items()}

    def saved_file(self):
        return self.folder / ".lilytv-debloat" / "tv-1.json"

    def use_list(self, text):
        path = self.folder / "my-list.txt"
        path.write_text(text, encoding="utf-8")
        self.extra = ["--list", str(path)]

    def turn_choice_on(self, package):
        text = (LISTS / "onn-4k-pro-gen1.txt").read_text(encoding="utf-8")
        self.use_list(text.replace(f"# {package} ", f"{package} "))

    def apply_all(self):
        self.assertEqual(0, self.run_tool("apply", answers=["yes", *GOOD_1, *GOOD, *KEEP_ADB]))


class Show(ToolTest):
    def test_shows_the_plan_and_changes_nothing(self):
        self.assertEqual(0, self.run_tool("show"))
        self.assertEqual([], self.changes())
        self.assertIn("onn. 4K Pro, first generation", self.out)
        self.assertIn("turns off 7 apps", self.out)
        self.assertRegex(self.out, rf"{FEEDBACK}\n +turn off")
        self.assertFalse(self.saved_file().exists())

    def test_a_choice_shows_and_stays_on(self):
        self.run_tool("show")
        for choice in ("com.netflix.ninja", DREAM, TALKBACK):
            self.assertRegex(self.out, rf"{re.escape(choice)}\n +your choice, stays on")

    def test_a_package_name_in_the_head_of_the_list_is_not_a_choice(self):
        self.run_tool("show")
        self.assertNotIn("com.onn.updatenotification", self.out)

    def test_shows_each_state(self):
        packages = self.tv["packages"]
        packages[FEEDBACK]["enabled"] = 3
        packages[CONSENT]["enabled"] = 2
        packages[ADS]["installed"] = False
        del packages[PERSONAL]
        self.run_tool("show")
        self.assertRegex(self.out, rf"{FEEDBACK}\n +already off \|")
        self.assertRegex(self.out, rf"{CONSENT}\n +already off, and ADB cannot change it")
        self.assertRegex(self.out, rf"{ADS}\n +not on this TV")
        self.assertRegex(self.out, rf"{PERSONAL}\n +not on this TV")
        self.assertIn("turns off 3 apps", self.out)

    def test_does_not_print_the_serial_number_or_address(self):
        self.run_tool("show")
        self.assertNotIn("SECRET-SERIAL", self.out)
        self.assertNotIn("192.0.2.10", self.out)


class Model(ToolTest):
    def test_each_different_value_gives_the_common_list(self):
        for name, value in [("ro.product.brand", "other"), ("ro.product.device", "SNB"),
                            ("ro.soc.model", "AMLS905X5M"), ("ro.build.version.release", "15")]:
            with self.subTest(name):
                self.world["tvs"][SERIAL] = onn_tv()
                self.world["tvs"][SERIAL]["props"][name] = value
                self.assertEqual(0, self.run_tool("show"))
                self.assertIn("We have not tested this TV.", self.out)
                self.assertRegex(self.out, rf"{PARTNER}\n +your choice, stays on")
                self.assertNotIn("netflix", self.out)

    def test_refuses_a_phone(self):
        self.tv["features"] = ["android.hardware.telephony"]
        self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
        self.assertIn("not a TV", self.out)
        self.assertEqual([], self.changes())

    def test_refuses_android_9(self):
        self.tv["props"]["ro.build.version.release"] = "9"
        self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
        self.assertIn("Android 10 or newer", self.out)
        self.assertEqual([], self.changes())


class Lists(ToolTest):
    def refused(self, line, text):
        self.use_list(f"# Group 1: test\n{FEEDBACK}\n{line}\n")
        before = self.states()
        self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
        self.assertIn(text, self.out)
        self.assertIn("Line 3", self.out)
        self.assertEqual([], self.changes())
        self.assertEqual(before, self.states())

    def test_refuses_a_package_that_the_tv_needs(self):
        for package in ["com.android.vending", "com.google.android.gms", "com.google.android.apps.mediashell",
                        "com.google.android.katniss", "com.android.providers.tv", LAUNCHERX, SETUP, PROJECTIVY, LILYTV,
                        LILYTV + ".test", "com.droidlogic", "com.droidlogic.tv.settings", "com.gretzky.GlobalKey",
                        "com.onn.updatenotification", "com.android.systemui", "com.google.android.ext.services",
                        "com.google.android.permissioncontroller", "com.android.tv.settings.overlay.jarvis"]:
            with self.subTest(package):
                self.refused(package, "never turns it off")

    def test_refuses_a_protected_package_also_as_a_choice(self):
        self.refused("# com.android.vending  # Play Store", "never turns it off")

    def test_refuses_a_package_that_is_not_in_this_version(self):
        self.refused("com.example.app", "this version cannot turn off")

    def test_refuses_an_onn_package_on_a_different_tv(self):
        self.tv["props"]["ro.product.device"] = "OTHER"
        self.refused("com.netflix.ninja", "this version cannot turn off")

    def test_refuses_text_that_is_not_a_package_name(self):
        for line in [f"{FEEDBACK};reboot", f"{FEEDBACK} {ADS}", "$(reboot)", "com", "--user", "com.ok.`id`"]:
            with self.subTest(line):
                self.refused(line, "not a correct package name")

    def test_refuses_a_double_line(self):
        self.refused(FEEDBACK, "two times")

    def test_reads_a_list_from_notepad(self):
        path = self.folder / "my-list.txt"
        path.write_bytes(b"\xef\xbb\xbf" + f"{FEEDBACK}   # note\r\n# {GAMES}   # games\r\n".encode())
        self.extra = ["--list", str(path)]
        self.assertEqual(0, self.run_tool("show"))
        self.assertIn("turns off 1 apps", self.out)
        self.assertRegex(self.out, rf"{GAMES}\n +your choice, stays on \| games")


class Apply(ToolTest):
    def test_turns_off_one_group_at_a_time_with_a_restart_after_each(self):
        self.apply_all()
        off = [f"pm disable-user --user 0 {name}" for name in GROUP_1]
        self.assertEqual([*off, "reboot", f"pm disable-user --user 0 {GAMES}", "reboot"], self.changes())
        self.assertTrue(all(self.state(name) == 3 for name in [*GROUP_1, GAMES]))
        self.assertEqual(0, self.state(DREAM))

    def test_only_a_typed_yes_starts_it(self):
        for answer in ("", "y", "no"):
            with self.subTest(answer):
                self.assertEqual(1, self.run_tool("apply", answers=[answer]))
                self.assertEqual([], self.changes())
        self.assertFalse(self.saved_file().exists())

    def test_saves_the_state_of_each_listed_package(self):
        self.tv["packages"][FEEDBACK]["enabled"] = 1
        self.tv["packages"][ADS]["enabled"] = 3
        self.apply_all()
        saved = json.loads(self.saved_file().read_text(encoding="utf-8"))["packages"]
        self.assertEqual(15, len(saved))
        self.assertEqual(["enabled", "disabled-user", "default"], [saved[name]["before"] for name in (FEEDBACK, ADS, DREAM)])

    def test_the_saved_state_has_no_serial_number_and_no_address(self):
        self.apply_all()
        text = self.saved_file().read_text(encoding="utf-8")
        self.assertNotIn("SECRET-SERIAL", text)
        self.assertNotIn("192.0.2.10", text)

    def test_the_first_saved_state_stays(self):
        self.apply_all()
        self.tv["packages"][FEEDBACK]["enabled"] = 1
        self.run_tool("apply", answers=["yes", *GOOD_1, *KEEP_ADB])
        self.assertEqual(3, self.state(FEEDBACK))
        saved = json.loads(self.saved_file().read_text(encoding="utf-8"))["packages"]
        self.assertEqual("default", saved[FEEDBACK]["before"])

    def test_keeps_the_screensaver_in_use(self):
        self.turn_choice_on(DREAM)
        for settings in ({"screensaver_components": f"{DREAM}/.service.Backdrop"},
                         {"screensaver_components": "null", "screensaver_default_component": f"{DREAM}/.service.Backdrop"}):
            with self.subTest(settings):
                self.tv["settings"].update(settings)
                self.run_tool("show")
                self.assertRegex(self.out, rf"{DREAM}\n +stays on: it is the screensaver in use")

    def test_turns_off_the_google_screensaver_if_a_different_one_is_in_use(self):
        self.turn_choice_on(DREAM)
        self.assertEqual(0, self.run_tool("apply", answers=["yes", *GOOD_1, *GOOD, *["yes"] * 9, *KEEP_ADB]))
        self.assertEqual(3, self.state(DREAM))

    def test_keeps_the_accessibility_service_keyboard_and_home_app_in_use(self):
        self.use_list(f"{TALKBACK}\n{GAMES}\n{FEEDBACK}\n{ADS}\n")
        self.tv["settings"].update({
            "accessibility_enabled": "1", "enabled_accessibility_services": f"com.example/.A:{TALKBACK}/.TalkBackService",
            "default_input_method": f"{GAMES}/.Keyboard"})
        self.tv["homes"], self.tv["role"] = [f"{FEEDBACK}/.Home"], FEEDBACK
        self.run_tool("show")
        self.assertRegex(self.out, rf"{TALKBACK}\n +stays on: its accessibility service")
        self.assertRegex(self.out, rf"{GAMES}\n +stays on: it is the keyboard")
        self.assertRegex(self.out, rf"{FEEDBACK}\n +stays on: it is the home app")
        self.assertIn("turns off 1 apps", self.out)

    def test_a_package_that_android_refuses_stays_on_and_the_rest_continues(self):
        self.tv["packages"][FEEDBACK]["stubborn"] = True
        self.apply_all()
        self.assertEqual([0, 3], [self.state(FEEDBACK), self.state(CONSENT)])
        self.assertIn(f"{FEEDBACK}: Android did not turn it off", self.out)
        self.run_tool("restore", answers=["yes", *KEEP_ADB])
        self.assertNotIn(f"pm default-state --user 0 {FEEDBACK}", self.log)

    def test_a_second_start_has_nothing_to_do(self):
        self.apply_all()
        self.assertEqual(0, self.run_tool("apply"))
        self.assertEqual([], self.changes())
        self.assertIn("nothing to do", self.out)

    def test_warns_about_debugging_if_the_standard_home_screen_is_off(self):
        self.apply_all()
        self.assertNotIn("last way back", self.out)
        self.tv["packages"][LAUNCHERX]["enabled"] = 3
        self.tv["packages"][GAMES]["enabled"] = 0
        self.run_tool("apply", answers=["yes", *GOOD, *KEEP_ADB])
        self.assertIn("last way back", self.out)


class FailedCheck(ToolTest):
    def only_group_1_is_back(self):
        self.assertEqual([0] * 6, [self.state(name) for name in GROUP_1])
        self.assertNotIn(f"pm disable-user --user 0 {GAMES}", self.log)
        self.assertIn("The tool stops here", self.out)

    def test_a_no_restores_the_group_and_stops(self):
        self.assertEqual(1, self.run_tool("apply", answers=["yes", "yes", "no"]))
        self.only_group_1_is_back()

    def test_a_no_in_group_2_keeps_group_1_off(self):
        self.assertEqual(1, self.run_tool("apply", answers=["yes", *GOOD_1, "no"]))
        self.assertEqual([3] * 6 + [0], [self.state(name) for name in [*GROUP_1, GAMES]])

    def test_the_checks_of_the_tool(self):
        broken = {
            "Home": {"role": "other"},
            "Network": {"network": "none"},
            "Settings": {"settings_app": ""},
        }
        for name, change in broken.items():
            with self.subTest(name):
                self.world["tvs"] = {SERIAL: {**onn_tv(), "tv_after_restart": change}}
                if name == "Home":
                    self.world["tvs"][SERIAL]["homes"].reverse()
                self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
                self.assertIn(f"FAILED  {name}", self.out)
                self.only_group_1_is_back()

    def test_cast_that_goes_off(self):
        self.tv["after_restart"] = {"com.google.android.apps.mediashell": {"enabled": 3}}
        self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
        self.assertIn("FAILED  Cast", self.out)
        self.only_group_1_is_back()

    def test_a_button_service_that_goes_off(self):
        self.tv["settings"].update({"accessibility_enabled": "1", "enabled_accessibility_services": f"{BUTTONS}/.Service"})
        self.tv["tv_after_restart"] = {"settings": {**self.tv["settings"], "enabled_accessibility_services": "null"}}
        self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
        self.assertIn("FAILED  Accessibility services", self.out)
        self.only_group_1_is_back()

    def test_an_app_that_is_on_again_after_the_restart(self):
        self.tv["after_restart"] = {ADS: {"enabled": 0}}
        self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
        self.assertIn("FAILED  The apps stay off", self.out)
        self.only_group_1_is_back()

    def test_skip_is_not_a_failure(self):
        self.assertEqual(0, self.run_tool("apply", answers=["yes", *["skip"] * 15, *KEEP_ADB]))
        self.assertIn("Not tested: Press Home. ", self.out)


class Connection(ToolTest):
    def test_lost_in_a_group_then_continue(self):
        self.tv["changes_left"] = 2
        self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
        self.assertIn("connection to the TV stopped", self.out)
        del self.tv["changes_left"]
        self.assertEqual(0, self.run_tool("apply", "--tv", SERIAL, answers=["continue", "yes", *GOOD_1, *GOOD, *KEEP_ADB]))
        self.assertIn("Off by this tool now: 2", self.out)
        self.assertEqual([3] * 7, [self.state(name) for name in [*GROUP_1, GAMES]])

    def test_lost_in_a_group_then_restore(self):
        before = self.states()
        self.tv["changes_left"] = 2
        self.run_tool("apply", answers=["yes"])
        del self.tv["changes_left"]
        self.assertEqual(0, self.run_tool("apply", "--tv", SERIAL, answers=["restore", "yes", *KEEP_ADB]))
        self.assertEqual(before, self.states())
        self.assertEqual(2, sum("default-state" in command for command in self.changes()))

    def test_a_change_without_an_answer_belongs_to_the_tool(self):
        before = self.states()
        self.tv["lose_answer"] = True
        self.assertEqual(1, self.run_tool("apply", answers=["yes"]))
        self.assertEqual(3, self.state(FEEDBACK))
        self.assertEqual(0, self.run_tool("restore", "--tv", SERIAL, answers=["yes", *KEEP_ADB]))
        self.assertEqual(before, self.states())

    def test_a_stop_during_the_checks_does_the_checks_again(self):
        self.assertEqual(1, self.run_tool("apply", answers=["yes", "yes", "yes"]))
        self.assertIn("No answer", self.out)
        self.assertEqual(1, self.run_tool("apply", answers=["continue", "yes", "no"]))
        self.assertEqual([0] * 6, [self.state(name) for name in GROUP_1])

    def test_show_tells_about_unfinished_work(self):
        self.run_tool("apply", answers=["yes"])
        self.assertEqual(0, self.run_tool("show"))
        self.assertIn("The last apply is not complete", self.out)
        self.assertEqual([], self.changes())

    def test_a_restore_that_stopped_can_continue(self):
        before = self.states()
        self.apply_all()
        self.tv["changes_left"] = 3
        self.assertEqual(1, self.run_tool("restore", answers=["yes"]))
        del self.tv["changes_left"]
        self.assertEqual(0, self.run_tool("restore", "--tv", SERIAL, answers=["yes", *KEEP_ADB]))
        self.assertEqual(before, self.states())

    def test_a_new_address_after_the_restart(self):
        new = "192.0.2.10:40001"
        self.tv["moves_to"] = new
        self.assertEqual(0, self.run_tool("apply", answers=["yes", "wrong", new, *GOOD_1, *GOOD, *KEEP_ADB]))

    def test_a_different_tv_at_the_new_address(self):
        other = onn_tv()
        other["props"]["ro.serialno"] = "OTHER"
        self.tv["moves_to"] = "192.0.2.10:40001"
        self.world["tvs"]["192.0.2.11:5555"] = {**other, "unplugged": True}
        self.run_tool("apply", answers=["yes", "192.0.2.11", "192.0.2.10:40001", *GOOD_1, *GOOD, *KEEP_ADB])
        self.assertIn("This is a different TV", self.out)
        states = [tv["packages"][GAMES]["enabled"] for tv in self.world["tvs"].values()]
        self.assertEqual([0, 3], sorted(states))

    def test_connects_to_an_address(self):
        self.tv["unplugged"] = True
        self.assertEqual(0, self.run_tool("show", answers=["192.0.2.10"]))

    def test_refuses_a_wrong_address(self):
        for address in ("192.0.2", "192.0.2.10:x", "192.0.2.10;reboot"):
            with self.subTest(address):
                self.assertEqual(1, self.run_tool("show", "--tv", address))
                self.assertIn("not a correct address", self.out)

    def test_a_tv_that_did_not_accept_the_computer(self):
        self.tv["state"] = "unauthorized"
        self.assertEqual(1, self.run_tool("show"))
        self.assertIn("Always allow from this computer", self.out)
        self.assertEqual([], self.log)

    def test_the_person_selects_one_of_two_tvs(self):
        self.world["tvs"]["192.0.2.11:5555"] = onn_tv()
        self.world["tvs"]["192.0.2.11:5555"]["props"]["ro.product.device"] = "OTHER"
        self.assertEqual(0, self.run_tool("show", answers=["3", "2"]))
        self.assertIn("We have not tested this TV.", self.out)

    def test_debugging_that_is_still_on(self):
        self.apply_all()
        self.run_tool("restore", answers=["yes", ""])
        self.assertIn("Debugging is still on", self.out)


class Restore(ToolTest):
    def test_gives_back_each_state_and_leaves_what_was_off(self):
        self.tv["packages"][FEEDBACK]["enabled"] = 1
        for package in (ADS, GAMES, LAUNCHERX, SETUP):
            self.tv["packages"][package]["enabled"] = 3
        before = self.states()
        self.assertEqual(0, self.run_tool("apply", answers=["yes", *GOOD_1, *KEEP_ADB]))
        self.assertNotEqual(before, self.states())
        self.assertEqual(0, self.run_tool("restore", answers=["yes", *KEEP_ADB]))
        self.assertEqual(before, self.states())
        self.assertIn("All 15 apps in the saved state have the state from before.", self.out)

    def test_apply_again_after_a_restore(self):
        before = self.states()
        self.apply_all()
        self.run_tool("restore", answers=["yes", *KEEP_ADB])
        self.apply_all()
        self.assertEqual(3, self.state(GAMES))
        self.run_tool("restore", answers=["yes", *KEEP_ADB])
        self.assertEqual(before, self.states())

    def test_leaves_an_app_that_the_person_changed_later(self):
        self.apply_all()
        self.tv["packages"][FEEDBACK]["enabled"] = 1
        self.run_tool("restore", answers=["yes", *KEEP_ADB])
        self.assertEqual(1, self.state(FEEDBACK))
        self.assertIn(f"{FEEDBACK}: changed later", self.out)
        self.assertIn(f"{FEEDBACK}: before default, now enabled", self.out)

    def test_needs_a_typed_yes(self):
        self.apply_all()
        self.assertEqual(1, self.run_tool("restore", answers=["no"]))
        self.assertEqual([], self.changes())

    def test_refuses_the_saved_state_of_a_different_tv(self):
        self.apply_all()
        self.extra = ["--state", str(self.saved_file())]
        self.tv["props"]["ro.serialno"] = "OTHER"
        self.assertEqual(1, self.run_tool("restore", answers=["yes"]))
        self.assertIn("from a different TV", self.out)
        self.assertEqual([], self.changes())

    def test_two_tvs_have_two_files(self):
        self.apply_all()
        self.tv["props"]["ro.serialno"] = "OTHER"
        self.tv["packages"][GAMES]["enabled"] = 0
        self.run_tool("apply", answers=["yes", *GOOD, *KEEP_ADB])
        self.assertTrue((self.folder / ".lilytv-debloat" / "tv-2.json").exists())

    def test_stops_at_a_file_that_it_cannot_read(self):
        self.apply_all()
        for text in ("{", "[]", '{"format": 1, "packages": {"a;reboot": {}}, "salt": "00", "code": "x"}'):
            with self.subTest(text):
                self.saved_file().write_text(text, encoding="utf-8")
                self.assertEqual(1, self.run_tool("restore", answers=["yes"]))
                self.assertEqual([], self.changes())

    def test_without_the_file_the_person_selects(self):
        self.apply_all()
        self.saved_file().unlink()
        self.assertEqual(0, self.run_tool("restore", answers=["2 7"]))
        self.assertEqual([f"pm default-state --user 0 {name}" for name in (CONSENT, GAMES)], self.changes())


class Check(ToolTest):
    def test_shows_what_is_on_again_after_an_update(self):
        self.apply_all()
        self.assertEqual(0, self.run_tool("check"))
        self.assertIn("All 7 apps that this tool turned off are still off.", self.out)
        self.tv["packages"][ADS]["enabled"] = 0
        self.assertEqual(0, self.run_tool("check"))
        self.assertRegex(self.out, rf"On again.*\n  {ADS}\n")
        self.assertEqual([], self.changes())
        self.run_tool("show")
        self.assertRegex(self.out, rf"{ADS}\n +on again: turn off")


class HomeCommands(ToolTest):
    def setUp(self):
        super().setUp()
        self.tv["packages"][LILYTV] = {"enabled": 0, "uid": 10200}
        self.tv["homes"].append(f"{LILYTV}/.HomeActivity")

    def buttons_service(self):
        self.tv["packages"][BUTTONS] = {"enabled": 0, "uid": 10149}
        self.tv["settings"].update({"accessibility_enabled": "1", "enabled_accessibility_services": f"{BUTTONS}/.Service"})

    def test_gives_lilytv_the_home_button(self):
        self.assertEqual(0, self.run_tool("full-home", answers=["yes", "", "yes"]))
        self.assertEqual([f"pm disable-user --user 0 {SETUP}", f"pm disable-user --user 0 {LAUNCHERX}",
                          f"cmd role add-role-holder --user 0 android.app.role.HOME {LILYTV}"], self.changes())
        self.assertIn("settings button of the remote can stop", self.out)

    def test_skips_what_is_already_off(self):
        self.tv["packages"][SETUP]["enabled"] = self.tv["packages"][LAUNCHERX]["enabled"] = 3
        self.assertEqual(0, self.run_tool("full-home", answers=["yes", "", "yes"]))
        self.assertEqual(1, len(self.changes()))

    def stops_before_a_change(self, text, answers=("yes", "", "yes")):
        self.assertEqual(1, self.run_tool("full-home", answers=answers))
        self.assertIn(text, self.out)
        self.assertEqual([], self.changes())

    def test_needs_lilytv(self):
        del self.tv["packages"][LILYTV]
        self.stops_before_a_change("not on this TV")

    def test_needs_lilytv_opened_one_time(self):
        self.tv["packages"][LILYTV]["never_opened"] = True
        self.stops_before_a_change("not opened yet")

    def test_needs_a_lilytv_that_can_be_the_home_app(self):
        self.tv["homes"].pop()
        self.stops_before_a_change("cannot be the home screen")

    def test_needs_a_way_back(self):
        self.tv["packages"][LAUNCHERX]["enabled"] = 2
        del self.tv["packages"][PROJECTIVY]
        self.stops_before_a_change("no other home screen")

    def test_needs_the_projectivy_service_off(self):
        self.tv["settings"].update({"accessibility_enabled": "1", "enabled_accessibility_services": f"{PROJECTIVY}/.Service"})
        self.stops_before_a_change("Projectivy takes the Home button")

    def test_a_button_app_that_lets_a_short_press_through_can_stay(self):
        self.buttons_service()
        self.assertEqual(0, self.run_tool("full-home", answers=["", "yes", "", "yes"]))
        self.assertEqual(LILYTV, self.tv["role"])

    def test_a_service_that_takes_the_press_stops_it(self):
        for press, text in [("service", "opened something"), ("both", "opened something"), ("none", "did not get the Home press")]:
            with self.subTest(press):
                self.buttons_service()
                self.tv["presses"] = [press]
                self.stops_before_a_change(text, answers=["", "yes"])

    def test_a_failure_puts_everything_back(self):
        self.tv["packages"][LAUNCHERX]["enabled"] = 1
        before = self.states()
        for name, change, answers in [("press", {"presses": ["none"]}, ["yes", ""]),
                                      ("person", {"presses": []}, ["yes", "", "no"]),
                                      ("no answer", {"presses": []}, ["yes"]),
                                      ("setup", {}, ["yes"])]:
            with self.subTest(name):
                self.tv.update(change)
                if name == "setup":
                    self.tv["packages"][LAUNCHERX]["stubborn"] = True
                self.assertEqual(1, self.run_tool("full-home", answers=answers))
                self.assertEqual(before, self.states())
                self.assertEqual(PROJECTIVY, self.tv["role"])
        self.assertEqual(f"pm default-state --user 0 {SETUP}", self.changes()[2])

    def test_turns_the_launcher_on_before_the_setup_package(self):
        self.tv["presses"] = ["none"]
        self.run_tool("full-home", answers=["yes", ""])
        self.assertEqual([f"pm default-state --user 0 {LAUNCHERX}", f"pm default-state --user 0 {SETUP}"], self.changes()[3:5])

    def test_lost_connection_names_the_way_back(self):
        self.tv["changes_left"] = 1
        self.assertEqual(1, self.run_tool("full-home", answers=["yes"]))
        self.assertIn('"restore-home"', self.out)

    def test_restore_home_gives_home_to_projectivy(self):
        self.tv["packages"][SETUP]["enabled"] = self.tv["packages"][LAUNCHERX]["enabled"] = 3
        self.tv["role"] = LILYTV
        self.assertEqual(0, self.run_tool("restore-home", answers=["yes"]))
        self.assertEqual([f"cmd role add-role-holder --user 0 android.app.role.HOME {PROJECTIVY}"], self.changes())

    def test_restore_home_to_the_standard_home_screen(self):
        expected = [f"pm default-state --user 0 {LAUNCHERX}", f"pm default-state --user 0 {SETUP}",
                    f"cmd role add-role-holder --user 0 android.app.role.HOME {LAUNCHERX}"]
        for name, args in [("option", ["--stock"]), ("no Projectivy", [])]:
            with self.subTest(name):
                self.tv["packages"][SETUP]["enabled"] = self.tv["packages"][LAUNCHERX]["enabled"] = 3
                self.tv["role"] = LILYTV
                if not args:
                    del self.tv["packages"][PROJECTIVY]
                self.assertEqual(0, self.run_tool("restore-home", *args, answers=["yes"]))
                self.assertEqual(expected, self.changes())


class Processes(ToolTest):
    processes = True

    def test_apply_and_restore_with_an_adb_program(self):
        self.tv["saves_at_once"] = True
        before = self.states()
        self.apply_all()
        self.assertEqual(3, self.state(GAMES))
        self.assertEqual(0, self.run_tool("restore", answers=["yes", *KEEP_ADB]))
        self.assertEqual(before, self.states())


class Package(unittest.TestCase):
    def test_works_without_the_home_commands(self):
        """A release does not have home.py."""
        with tempfile.TemporaryDirectory() as folder:
            copy = Path(folder) / "debloat.py"
            copy.write_bytes(TOOL.read_bytes())
            result = subprocess.run([sys.executable, str(copy), "--help"], capture_output=True, encoding="utf-8")
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertIn("apply", result.stdout)
            self.assertNotIn("full-home", result.stdout)


if __name__ == "__main__":
    unittest.main()
