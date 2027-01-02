# LilyTV debloat tool

This tool turns off apps on a Google TV that you do not want, for example the feedback and ad functions of Google. It can restore them later.

- It turns apps off. It does not delete an app or its data.
- It shows each change first, and it does nothing before you type `yes`.
- It saves what was on or off, and it restores only what it changed.
- It needs no root.

Do not expect a faster TV or more free storage. We measured neither.

We tested the full list on one TV: the onn. 4K Pro of 2024 with Android 14. Each other Google TV gets a shorter list, and we have not tested that list. The TV must have Android 10 or newer.

## What you need

1. A computer with Windows, Mac or Linux, in the same network as the TV.
2. [Python](https://www.python.org/downloads/) 3.10 or newer. On Windows, select "Add python.exe to PATH" during the installation.
3. The `adb` program of Google. Download [SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) and unpack it.
4. This tool. Download the newest `lilytv-debloat` file from the [releases page](https://github.com/azimamdan/LilyTV/releases) and unpack it.

## Prepare the TV

The names of the menus can be different on your TV.

1. Open Settings > System > About.
2. Go down to the build number, "Android TV OS build". Press OK on it seven times. The TV says that you are a developer.
3. Go back to System and open Developer options.
4. Turn on USB debugging.
5. Open Settings > Network & Internet and select your network. Write down the IP address.

If your TV has only Wireless debugging, turn that on. Select "Pair device with pairing code", and type this on the computer with the address and the code from the TV: `adb pair ADDRESS:PORT`.

## Start the tool

Open a terminal in the folder of the tool. On Windows, open the folder, type `cmd` in the address bar and press Enter.

| | Command |
|---|---|
| Windows | `py debloat.py show --adb C:\platform-tools\adb.exe` |
| Mac, Linux | `python3 debloat.py show --adb ~/platform-tools/adb` |

Change the path after `--adb` to the place where you unpacked Platform-Tools. You can leave `--adb` out if the computer finds `adb` without it.

The tool asks for the address of the TV. The TV then asks if it can trust your computer. Select "Always allow from this computer", then "Allow".

## Commands

Use one of these words in the place of `show`.

| Command | What it does |
|---|---|
| `show` | Shows what the tool would turn off. Changes nothing |
| `apply` | Turns the apps off, one group at a time |
| `check` | Shows what is on again, for example after an update of the TV. Changes nothing |
| `restore` | Gives the apps the state from before |

Start with `show`. Then use `apply`.

After each group, `apply` restarts the TV and asks you to test some functions with the remote. Answer `yes`, `no` or `skip`. If you answer `no`, the tool restores that group and stops.

If the connection stops, start the same command again. The tool shows what is done and asks if you want to continue or restore.

## Select more or fewer apps

The lists are in the folder `lists`. Open the list that `show` names in a text editor, for example Notepad.

- A line that starts with `# com.` is a choice, and it stays on. Remove the `#` to turn that app off.
- To keep an app on, put a `#` in front of its line.

Read the note at the end of the line first. You cannot add other apps: the tool refuses each name that is not in its own list. It also keeps an app on that the TV uses now, for example the keyboard or the screensaver.

On the onn. 4K Pro, these two choices have an effect that is easy to miss:

- Without the Google screensaver (`com.google.android.apps.tv.dreamx`), the screensaver menu in Settings goes away. The screensaver that you selected before stays selected.
- Without YouTube (`com.google.android.youtube.tv`), the YouTube app on your phone can possibly not cast to the TV. Other apps can.

An update from the Play Store can turn an app on again. Use `check` to see it.

## Keep the saved state

The saved state is in the folder `.lilytv-debloat` in your user folder. It has no serial number and no address, and the tool sends it nowhere. Do not delete it: `restore` uses it.

If the file is gone, `restore` shows which apps of the list are off, and you select the ones to turn on.

## Without the tool

You can turn on one app by hand. Use the package name from the list:

    adb shell pm default-state --user 0 PACKAGE

## When you are ready

Turn USB debugging and Wireless debugging off again. While debugging is on, a different device in your network could try to connect to the TV.

A second profile on the TV keeps its own apps. The tool changes only the main user.

If something does not operate, [open an issue](https://github.com/azimamdan/LilyTV/issues). Do not put the address or the serial number of your TV in it.
