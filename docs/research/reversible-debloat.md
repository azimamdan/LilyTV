# Which debloat steps are safe and reversible?

Research for [issue #6](https://github.com/azimamdan/LilyTV/issues/6), 2026-12-31. Nobody touched a TV for this work.

## Short answer

- Use only `pm disable-user --user 0`. It needs no root, and you can undo it. Do not uninstall.
- Save the state of each package before you change it. Restore that saved state.
- The safe list is short: feedback, ad and learning modules, and optional apps you do not use.
- Do not disable the stock launcher or the setup package (`setupwraith`). Projectivy already hides the stock home screen.
- We found no measurement that shows a speed gain on the onn. 4K Pro. Expect a small effect on privacy and storage.
- There are two onn. 4K Pro generations ([second one](https://androidpctv.com/walmart-onn-4k-pro-streaming-device-2026/)). We must know which one you have.

## Evidence labels

- **[V]** Verified in a primary source (Android 14 source code, official page, tool source code).
- **[C]** Community report. One person or project says it. We did not test it.
- **[I]** Our inference.

Android links point to tag `android-14.0.0_r1`. The onn firmware can differ from it. **[I]**

## 1. Disable, uninstall, and settings changes

| Method | What happens | How to restore |
|---|---|---|
| `pm disable-user --user 0 PKG` | The package cannot run. The app file and data stay. | `pm default-state --user 0 PKG` if it was in the default state. Else `pm enable --user 0 PKG`. |
| `pm uninstall -k --user 0 PKG` | Marks a system app as not installed for user 0. App data stays. | `cmd package install-existing --user 0 PKG` |
| `pm uninstall --user 0 PKG` | Same, and deletes the app data. | The same command. The data does not come back. |
| `appops set PKG OP MODE` | Blocks one operation. The app still runs. | Set the old mode again. Read it first with `appops get`. |
| `settings put NAMESPACE KEY VALUE` | Changes one system setting. | Put the old value. If there was none, use `settings delete`. |

Facts from the source code:

- The ADB shell can move a whole package only between *default*, *enabled* and *disabled by user*. A package in the plain *disabled* state (some factory packages) cannot be changed. The tool must skip it. **[V]** ([source](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/PackageManagerService.java#3914))
- A per-user uninstall of a system app keeps the app file. It also resets the enabled state. **[V]** ([command](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/PackageManagerShellCommand.java#2269), [delete code](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/DeletePackageHelper.java#588))
- Even with `-k`, Android clears the app's keystore keys and default-app choices. An app can ask you to sign in again. **[V]** ([source](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/DeletePackageHelper.java#534); sign-in effect **[I]**)
- The restore commands exist: [install-existing](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/PackageManagerShellCommand.java#1732), [appops](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/appop/AppOpsService.java#4587), [settings](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/packages/SettingsProvider/src/com/android/providers/settings/SettingsService.java#475). **[V]** `appops reset` sets defaults, not your old values. **[I]**

### What survives

| Event | Result |
|---|---|
| Restart | The state stays. Android saves it per user in the data partition. **[V]** ([source](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/Settings.java#1515)) |
| App update (Play Store or system module) | An install can set the package to *default* (enabled) again, unless the installer asks to keep the state. **[V]** ([source](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/InstallPackageHelper.java#2240)) |
| System (OTA) update | Most changes stay **[I]**. It can enable some packages again or give Home back to the stock launcher. **[C]** ([one example](https://github.com/humblemuzzu/dumbtv/blob/c0e56467233407f50e58e5dfed8bec2d58a1e840/data/androidtv/packages.txt#L138), [another](https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/docs/TROUBLESHOOTING.md?plain=1#L62)) |
| Factory reset | All changes go away, because the reset erases the data partition. **[I]** |
| Second Google TV profile | It is a separate Android user. Changes to user 0 do not apply to it. **[C]** ([source](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/docs/TROUBLESHOOTING.md?plain=1#L542)) |

## 2. Ads, speed, storage, tracking

- **Ads:** The stock home screen (`launcherx`) is the main visible source. Projectivy replaces what you see. **[I]**
- **Apps only mode** (an official setting) hides personal recommendations. Sponsored content stays. It also turns off Search and Google Assistant. **Do not use it**, because voice search must work. **[V]** ([Google](https://support.google.com/googletv/answer/10070784?hl=en))
- **Speed:** No measured data for this box. **[I]**
- **Storage:** Unused apps are the only real gain. A disabled preinstalled app does not free its system space. **[I]**
- **Tracking:** Feedback packages and the Privacy Sandbox modules are the candidates. Google Play services stays, so Google still gets data. **[I]**

## 3. Candidate list

Evidence names: **onn-Pro-2024** = a [device profile](https://github.com/humblemuzzu/dumbtv/blob/c0e56467233407f50e58e5dfed8bec2d58a1e840/catalog/devices/androidtv-onn-streaming-device-4k-pro.yaml) with its [list](https://github.com/humblemuzzu/dumbtv/blob/c0e56467233407f50e58e5dfed8bec2d58a1e840/data/androidtv/packages.txt#L11) (status "partial", one box; we infer it is the 2024 model). **onn-Pro-G2** = a [second-generation list](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/examples/onn-4k-pro-gen2/debloat.txt) (one box). **UAD** = [Universal Android Debloater NG list](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/blob/eeff282b7faced0b9a082ce80d76c3ff9f6b8908/resources/assets/uad_lists.json) (mostly phone data). All three are **[C]**.

### A. Proposed default list (Google TV in general)

| Package | What stops | Evidence |
|---|---|---|
| `com.google.android.feedback` | Crash and feedback upload | onn-Pro-2024, onn-Pro-G2, UAD |
| `com.android.tv.feedbackconsent` | TV feedback consent screen or collector | onn-Pro-2024, onn-Pro-G2 |
| `com.android.adservices.api` | Privacy Sandbox ad functions | onn-Pro-2024, onn-Pro-G2, UAD |
| `com.android.ondevicepersonalization.services` | On-device personalisation | onn-Pro-2024, onn-Pro-G2, UAD |
| `com.android.federatedcompute.services` | On-device learning from your use | onn-Pro-2024, onn-Pro-G2, UAD |

Some devices name the last three `com.google.android.…` ([example](https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/examples/google-chromecast-gtv-4k/debloat.txt)). The tool must check which names exist.

### B. Optional, you choose

| Package | What you lose | Evidence |
|---|---|---|
| `com.google.android.apps.tv.dreamx` | Ambient screensaver (with promotion art) and its Google Photos slideshow. Set another screensaver. | onn-Pro-2024, onn-Pro-G2 |
| `com.google.android.partnersetup` | Partner setup and referral data | onn-Pro-2024, UAD |
| `com.google.android.play.games` | Play Games | onn-Pro-G2, UAD |
| `com.google.android.videos` | Google TV movie app | UAD; not always present |
| `com.google.android.youtube.tvmusic` | YouTube Music | UAD |
| `com.netflix.ninja`, `com.netflix.tokenmanager` | Netflix and possibly its remote button | onn-Pro-2024, onn-Pro-G2 |
| `com.google.android.youtube.tv` | YouTube | UAD |
| `com.google.android.marvin.talkback` | Screen reader for blind users | onn-Pro-G2, UAD |
| `com.android.printspooler` | Printing. UAD warns that a settings submenu can break. | onn-Pro-2024, onn-Pro-G2, UAD |

### C. Never touch

| Package | Needed for |
|---|---|
| `com.android.vending`, `com.google.android.gms`, `com.google.android.gsf` | Play Store, casting, sign-in |
| `com.google.android.apps.mediashell` | Chromecast built-in. Some video apps also [play through it](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/docs/TROUBLESHOOTING.md?plain=1#L583). |
| `com.google.android.katniss` | Voice search, Assistant |
| `com.google.android.tv.remote.service` | Phone remote. On one onn model, also the [remote's microphone](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/examples/onn-4k-plus-2025/debloat.txt#L13). |
| `com.google.android.inputmethod.latin` | On-screen keyboard |
| `com.google.android.apps.tv.launcherx` | Stock home. On one onn box, voice search for [titles needs it](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/examples/onn-4k-streaming-box-2023/debloat.txt#L37). Some remote buttons need it too. |
| `com.google.android.tungsten.setupwraith` | See the warning below |
| `com.spocky.projengmenu` | Projectivy |
| `com.android.tv.settings`, `com.android.settings`, `com.android.systemui`, `com.android.shell`, permission controller, package installer, ext services, mainline overlays | Android itself and ADB. A list that removed core parts [left a stick unable to start](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/docs/TROUBLESHOOTING.md?plain=1#L802). |
| `com.android.providers.tv`, `com.google.android.webview`, `com.google.android.configupdater` | Home screen channels, web views, security configuration |
| `com.droidlogic.*`, `com.gretzky.GlobalKey`, `com.onn.bluetoothconnect` | onn hardware: HDMI, picture, remote buttons, Bluetooth |
| `com.google.android.tv.dfuservice`, `com.google.android.tv.axel` | Remote firmware updates, IR and audio control |

**Warning for `setupwraith`.** Community lists disable it to replace the launcher. We do not need that. It can cause three problems, all **[C]**:

- Android deletes the [saved Wi-Fi network](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/docs/TROUBLESHOOTING.md?plain=1#L990) if this package created it.
- On a Google Chromecast, [casting stops](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/docs/TROUBLESHOOTING.md?plain=1#L1217). Not tested on onn.
- If `launcherx` is off while `setupwraith` is on, some TVs got [stuck or reset](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/docs/TROUBLESHOOTING.md?plain=1#L998).

### D. Unknown: do not touch

| Package | Reason |
|---|---|
| `com.onn.updatenotification` | Sources disagree: [update "nagger"](https://github.com/humblemuzzu/dumbtv/blob/c0e56467233407f50e58e5dfed8bec2d58a1e840/data/androidtv/packages.txt#L25) or the [system updater](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/examples/onn-4k-pro-gen2/debloat.txt). |
| `com.gretzky.hwinfo` | Function not verified |
| `com.google.android.tvrecommendations`, `com.google.android.backdrop`, `com.google.android.tv.remotecontrol.logging`, `com.google.android.apps.tv.netoscope` | On other TVs' lists, not on the onn lists. Effect on this box not verified. |
| `com.android.providers.calendar`, `…contacts`, `…userdictionary`, `com.google.android.syncadapters.calendar` | onn-Pro-G2 disables them. No ad benefit, and UAD rates the providers "Expert". |
| Every package not named here | Not checked |

We found **no onn-only package that is proven safe to disable**.

### Needed functions

| Function | Keep |
|---|---|
| Play Store | `vending`, `gms`, `gsf` |
| Casting | `mediashell`, `gms`; keep `setupwraith` |
| Voice search | `katniss`, `tv.remote.service`, `gms`, `launcherx` |
| Projectivy | itself, TV settings (to grant its accessibility permission) **[I]** |
| Stock launcher | `launcherx`, `gms` **[I]** |
| HDMI input | **The box has no HDMI input.** It only sends video to the TV. **[C]** ([source](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/examples/onn-4k-pro-gen2/debloat.txt#L8)) Keep `com.droidlogic.*` for HDMI control (CEC). |

## 4. Existing tools

| Tool | What it does | What we can use |
|---|---|---|
| [glass-tv-home](https://github.com/azimamdan/glass-tv-home/tree/de8f5928181a90340d4d9c0b386806f3b1e3d7af/tools) (MIT) | `disable.sh`/`.ps1` disable a text list. `tv.py` is a Python ADB client. `cache-clean.sh` runs `pm trim-caches`. [Tests](https://github.com/azimamdan/glass-tv-home/tree/de8f5928181a90340d4d9c0b386806f3b1e3d7af/tests) check list format and paths. **[V]** | List format, `tv.py`, test ideas. **Do not use `restore.sh` as it is:** it enables every listed package, sets fixed animation values, and assumes `tvlauncher` as the stock launcher. **[V]** |
| [cleanyourtv](https://github.com/Gathin23/cleanyourtv/tree/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/tools) (MIT), the newer base of glass-tv-home | [`recovery.py`](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/tools/recovery.py) saves the old state. `check.py` finds changes that an update undid. Guards for core packages and Wi-Fi. **[V]** | These ideas, or the code with its copyright notice. **Best source.** |
| [UAD NG](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/tree/eeff282b7faced0b9a082ce80d76c3ff9f6b8908) (GPL-3.0) | Computer program with package ratings, [backup and restore](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/blob/eeff282b7faced0b9a082ce80d76c3ff9f6b8908/crates/uad-core/src/save.rs). **[V]** | Read it as a reference. Do not copy its code or list text into our MIT project. |
| [Canta](https://github.com/samolego/Canta/tree/7cf202f7f604bb4ebc7659a7e74bce392946350b) (LGPL-3.0) | On-device uninstaller that needs Shizuku. TV remote support is not stated. **[V]** | Nothing to copy. |

## 5. How a non-technical person can run it

All ways need Developer options and debugging on. Turn debugging off afterwards. On some onn boxes, USB debugging opens a network ADB port with no pairing code. **[C]**

| Way | Good | Bad |
|---|---|---|
| Computer script | Simplest to build and to test. Restore can work when the TV screen is broken, if ADB is on. **[I]** | Needs a computer on the same network. |
| Phone app | No computer. Community apps [exist](https://github.com/Gathin23/cleanyourtv/blob/bd19f087e7cad689bceea9c2f1d95c7c92c11d82/README.md?plain=1#L417) **[C]**; we did not check them. | We must build and maintain an app. |
| On-device app (ADB or Shizuku) | No second device. | Needs wireless debugging. [Shizuku must start again after each restart](https://shizuku.rikka.app/guide/setup/) **[V]**. More work. **[I]** |

## Recommendation

1. Build a **computer script** first. A helper in the family runs it.
2. Default: group A only. Ask one question for each group B item.
3. Check the model and build first. Show each change before it happens.
4. Save installed state, enabled state and changed settings. Restore those values. Never overwrite the first backup.
5. Use `disable-user` only. Refuse group C, even if a list names it.
6. Add a `check` command to run after updates.
7. Change one group, restart, and test the functions before the next group.

**Main risks:** an update enables packages again; a list for another model breaks a function; a factory reset undoes all changes; a second profile stays unchanged.

The final list is your decision.

## Needs a test on the TV

- Model, generation, build, and the full package list (keep it in `private/`).
- Which group A and B names exist, and their state before any change.
- After group A, with a restart: casting, voice search (also by title), Play Store, Projectivy Home button, remote buttons, HDMI control.
- Restore: the saved state returns exactly.
- After the next system update: which packages came back.
- Speed and free memory before and after. Without this, we claim no gain.
- Whether TV settings offer "delete advertising ID" and "usage and diagnostics" switches.

## Open questions

- Which onn. 4K Pro do you have: 2024, or the second generation (Amlogic S905X5M)? Google's [device list](https://storage.googleapis.com/play_public/supported_devices.csv) names one 4K Pro model, `SNA` **[V]**. We infer that it is the 2024 one.
- The box has no HDMI input. What must "HDMI inputs" on the home screen do?
- Do you use Netflix, YouTube Music, Play Games or the screensaver?
- May we use cleanyourtv as a reference, in addition to glass-tv-home?
