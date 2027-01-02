"""A simulated adb program with one or more simulated TVs.

FAKE_TV names a JSON file with the TVs. Each command that arrives is added to its "log".
A command that this file does not know fails, so the tool cannot use one that no test has seen.
"""
import json
import os
import shlex
import sys
import time

CHANGES = ("pm disable-user", "pm default-state", "pm enable", "cmd role add-role-holder")
MARK = "; echo exit=$?"
ACTIONS = {"android.intent.action.MAIN": "home", "android.settings.SETTINGS": "settings"}


def lost(serial):
    print(f"adb: device '{serial}' not found", file=sys.stderr)
    return 1


def user_line(package):
    return (f"    User 0: ceDataInode=1560 installed={str(package.get('installed', True)).lower()} hidden=false "
            f"suspended=false stopped=false notLaunched={str(package.get('never_opened', False)).lower()} "
            f"enabled={package['enabled']} instant=false virtual=false")


def dump_package(tv, name):
    package = tv["packages"].get(name)
    if package is None:
        return 0, f"Unable to find package: {name}"
    return 0, "\n".join([
        "Packages:", f"  Package [{name}] (81c53af):", "    appId=10063", user_line(package),
        "      lastDisabledCaller: shell:1000", "",
        "Hidden system packages:", f"  Package [{name}] (f10ca0b):", user_line({"enabled": 0})])


def set_state(tv, name, new):
    package = tv["packages"].get(name)
    if package is None:
        return 255, f"java.lang.IllegalArgumentException: Unknown package: {name}"
    if package["enabled"] in (2, 4) or package.get("stubborn"):
        return 255, "java.lang.SecurityException: Shell cannot change component state"
    # Android writes the change to the storage 10 seconds later. A restart before that loses it.
    if not tv.get("saves_at_once"):
        tv.setdefault("not_written", {}).setdefault(name, [package["enabled"], 0])[1] = tv["clock"] + 10
    package["enabled"] = new
    return 0, f"Package {name} new state"


def home(tv):
    def usable(name):
        return tv["packages"].get(name.split("/")[0], {}).get("enabled") in (0, 1)
    if tv.get("home_ignores_role"):
        return tv["homes"][0]
    for name in tv["homes"]:
        if name.split("/")[0] == tv["role"] and usable(name):
            return name
    return next((name for name in tv["homes"] if usable(name)), "com.android.tv.settings/.system.FallbackHome")


def logcat(tv):
    """Each call shows the result of the next press of Home in tv["presses"]."""
    press = tv["presses"].pop(0) if tv.get("presses") else "android"
    now = time.time() + 1
    start = "{:.3f}   708   748 I ActivityTaskManager: START u0 {{act=android.intent.action.MAIN cat=[{}] cmp={}}} with LAUNCH_SINGLE_TASK from uid {} (BAL_ALLOW_ALLOWLISTED_UID) result code=0"
    by_android = start.format(now, "android.intent.category.HOME", home(tv), 0)
    by_service = start.format(now, "android.intent.category.LEANBACK_LAUNCHER", "com.example.other/.Main", 10149)
    old = start.format(now - 900, "android.intent.category.HOME", home(tv), 0)
    return [old] + {"android": [by_android], "service": [by_service], "both": [by_service, by_android], "none": []}[press]


def one(tv, command):
    words = shlex.split(command)
    if words[:3] == ["pm", "disable-user", "--user"]:
        return set_state(tv, words[4], 3)
    if words[:3] == ["pm", "default-state", "--user"]:
        return set_state(tv, words[4], 0)
    if words[:3] == ["pm", "enable", "--user"]:
        return set_state(tv, words[4], 1)
    if words[:2] == ["dumpsys", "package"]:
        return dump_package(tv, words[2])
    if words[0] == "getprop":
        return 0, tv["props"].get(words[1], "")
    if words[:2] == ["settings", "get"]:
        return 0, tv["settings"].get(words[3], "null")
    if command == "pm list features":
        return 0, "\n".join(f"feature:{name}" for name in tv["features"])
    if command == "pm list packages -U":
        return 0, "\n".join(f"package:{name} uid:{p.get('uid', 10063)}" for name, p in tv["packages"].items())
    if command == "cat /proc/sys/kernel/random/boot_id":
        return 0, f"boot-{tv['boots']}"
    if command == "dumpsys connectivity":
        return 0, f"Active default network: {tv.get('network', '100')}"
    if words[:3] == ["cmd", "package", "resolve-activity"]:
        kind = ACTIONS[words[words.index("-a") + 1]]
        found = home(tv) if kind == "home" else tv.get("settings_app", "com.android.tv.settings/.MainSettings")
        return 0, f"priority=0 preferredOrder=0 match=0x108000 specificIndex=-1 isDefault=true\n{found}" if found else "No activity found"
    if words[:3] == ["cmd", "package", "query-activities"]:
        found = [n for n in tv["homes"] if tv["packages"].get(n.split("/")[0], {}).get("enabled") in (0, 1)]
        found.append("com.android.tv.settings/.system.FallbackHome")
        return 0, "\n".join([f"{len(found)} activities found:"] + [f"  Activity #{i}:\n    priority=0\n    {n}" for i, n in enumerate(found)])
    if words[:3] == ["cmd", "role", "add-role-holder"]:
        tv["role"] = words[-1]
        return 0, ""
    if command == "am start -a android.settings.SETTINGS":
        return 0, "Starting: Intent"
    if command == "date +%s.%N":
        return 0, f"{time.time():.9f}"
    if words[0] == "logcat":
        return 0, "\n".join(logcat(tv))
    return 127, f"fake adb does not know: {command}"


def connected(world, serial):
    tv = world["tvs"].get(serial)
    if tv is None:
        return None
    if tv.get("down", 0) > 0:
        tv["down"] -= 1
        return None
    return tv if tv.get("state", "device") == "device" else None


def run(world, args):
    if args == ["devices"]:
        print("List of devices attached")
        for serial, tv in world["tvs"].items():
            if not tv.get("unplugged") and not tv.get("down"):
                print(f"{serial}\t{tv.get('state', 'device')}")
        return 0
    if args[0] == "connect":
        tv = world["tvs"].get(args[1])
        if tv is None:
            print(f"failed to connect to {args[1]}")
            return 1
        tv["unplugged"] = False
        print(f"connected to {args[1]}")
        return 0
    if args[0] == "disconnect":
        return 0
    serial = args[1]
    tv = connected(world, serial)
    if tv is None or tv.get("unplugged"):
        return lost(serial)
    if args[2:] == ["reboot"]:
        world["log"].append("reboot")
        tv["boots"] += 1
        for name, (old, written_at) in tv.pop("not_written", {}).items():
            if tv["clock"] < written_at:
                tv["packages"][name]["enabled"] = old
        tv["down"] = 2
        tv["packages"].update(tv.pop("after_restart", {}))
        tv.update(tv.pop("tv_after_restart", {}))
        if "moves_to" in tv:
            world["tvs"][tv.pop("moves_to")] = world["tvs"].pop(serial)
        return 0
    assert args[2] == "shell" and len(args) == 4 and args[3].endswith(MARK), args
    for command in args[3].removesuffix(MARK).split(MARK + "; "):
        world["log"].append(command)
        change = command.startswith(CHANGES)
        if change:
            if tv.get("changes_left") == 0:
                tv["unplugged"] = True
                return lost(serial)
            if "changes_left" in tv:
                tv["changes_left"] -= 1
        code, out = one(tv, command)
        print(out)
        # The TV did the change, but the answer does not arrive.
        if change and tv.pop("lose_answer", False):
            tv["unplugged"] = True
            return lost(serial)
        print(f"exit={code}")
    return code


def main():
    path = os.environ["FAKE_TV"]
    with open(path, encoding="utf-8") as file:
        world = json.load(file)
    try:
        return run(world, sys.argv[1:])
    finally:
        with open(path, "w", encoding="utf-8") as file:
            json.dump(world, file)


if __name__ == "__main__":
    sys.exit(main())
