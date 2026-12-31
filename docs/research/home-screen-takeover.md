# How can LilyTV become the home screen on Google TV?

Research for [issue #5](https://github.com/azimamdan/LilyTV/issues/5). Target: onn. 4K Pro, Android TV OS 14. Date: 2026-12-31. No test ran on a device.

Labels: **[V]** verified in source code or official documents. **[C]** community report. **[I]** inference. AOSP facts are from stock Android 14. The onn firmware can differ.

## Short answer

- The reliable method is to turn off the stock home screen with ADB. Then LilyTV becomes the home screen. You can turn the stock home screen on again.
- The default home setting alone probably does not work. On other Google TV devices, the stock launcher has a higher system priority.
- An accessibility service can catch the Home button without ADB changes to the stock launcher. It is less reliable.
- The onn box has no HDMI input. It has one HDMI port, to the television.
- Casting, voice search and Play Store are separate apps. Keep them on. Some remote buttons can stop.

## How Android picks the home screen

- A launcher declares an activity for `MAIN` + `HOME`. There is one holder of the [home role][roles]. **[V]**
- Android compares intent priority **before** it looks at the user's default. A higher priority wins. **[V]** ([code][priority])
- A normal app is capped at priority 0. A privileged system app keeps its priority. **[V]** ([code][cap])
- On one Google TV 14 box, the stock launcher (`launcherx`) has priority 2 and the setup wizard (`setupwraith`) has 1. **[C]** ([glass notes][xiaomi])
- `cmd package set-home-activity` only sets the role. **[V]** ([code][sethome]) On Google TV it can print `Success` and change nothing. **[C]** ([glass][trouble]; [Projectivy #605][p605])

## Methods

| Method | Effect | Risks | Reversal |
|---|---|---|---|
| **Home role** (Settings or ADB) | Enough only if no HOME app has a higher priority. | On Google TV, the stock launcher probably still wins. **[I]** | Set the old holder. |
| **Accessibility service** | Catches Home [before the system does][a11ykey] **[V]**, then opens LilyTV. The service may [open activities from the background][a11ybal] **[V]**, also after boot. | See below. | Turn the service off in Settings. |
| **Turn off stock** (`pm disable-user --user 0`) | `launcherx` and `setupwraith` no longer compete. LilyTV is a real home screen. | No stock home if LilyTV fails. Some buttons stop. A wrong order can cause a crash loop. | `pm enable` for both packages. |
| **Button remapper app** | An accessibility service from another developer ([FLauncher method 1][flauncher]). | Same as above, plus one more app. | Remove the mapping. |
| **Boot receiver + "display over other apps"** | Opens LilyTV after boot ([permission exempts the start][saw]). **[V]** | Does not take the Home button. The stock screen shows first. | Remove the permission. |

ADB is the tool for the role and for turning off packages. It is not a separate method. No method here needs root.

**Accessibility service risks**

- A force-stop [turns the service off][forcestop]. **[V]**
- Android 13+ marks an app installed from a local or downloaded file as [restricted][restrict] **[V]**, and then [refuses its accessibility service][a11yallow] **[V]**. An `adb install` normally avoids this, and `adb shell appops set <package> ACCESS_RESTRICTED_SETTINGS allow` should remove it. **[I]** An onn 4K Pro (2024) owner could not turn on Projectivy's service; the cause is not proven. **[C]** ([#489][p489])
- The stock launcher stays under LilyTV and can flash after boot or Back. **[C]** ([#605][p605])
- A consumed Home press skips the system's Home handling, which also [turns on the TV through HDMI-CEC][homecec]. That probably stops working. **[I]**
- It can block the Bluetooth pairing dialog. **[C]** ([#101][p101])
- Some TV makers turn it off after a restart. **[C]** ([glass][trouble], [#415][p415])

**Turn off stock: safe order** **[C]** ([glass install script][glassinstall] and [box notes][xiaomi])

1. Install LilyTV and confirm that it starts and does not crash.
2. Disable `com.google.android.tungsten.setupwraith`.
3. Disable `com.google.android.apps.tv.launcherx`.
4. Set LilyTV as the home role. Confirm with `cmd package resolve-activity`. Press Home.

In the wrong order, setupwraith can take Home, crash-loop the system and drop Wi-Fi. Enable setupwraith again before a factory reset. **[C]** ([glass][trouble])

## Other launchers

- **Projectivy** is closed source; its [repository][projrepo] holds issues and device files. It offers an accessibility override. **[C]** ([#489][p489]) Since 4.73 it starts as a real HOME task after boot. **[C]** ([#605][p605], with the developer's replies)
- **[FLauncher][flauncher]** declares HOME. Its guide remaps Home, or disables `launcherx` and `setupwraith`.
- **[LtvLauncher][ltv]** (FLauncher fork, GPL-3.0: do not copy code) has an [accessibility service that consumes Home][ltvkey] and an [optional boot receiver][ltvboot].
- **[glass-tv-home][glass]** (MIT) disables the stock launcher, sets the role, [checks health and rolls back][glassinstall]. Its [Home key service][glasskey] is optional.

**Two installed launchers**

- With equal priority, the user's default wins. **[V]** A change in the set of HOME apps [can drop that default][drop]. **[V]**
- Two accessibility services that filter keys [both receive each Home press][dispatch]. **[V]** Both can then open their launcher, and the winner is not predictable. **[I]** Turn on only one.

## HDMI inputs

**The box.** The maker's [quick start guide][qsg] (third-party copy; first model, December 2023) shows Reset, Ethernet, HDMI, USB 3.0 and Power. HDMI connects the box to the television. There is no HDMI input. **[V]** A 2026 second model exists; I did not verify its ports, but no source showed an input.

**On a TV that has inputs**, a launcher:

1. Reads [`TvInputManager.getTvInputList()`][tvlist].
2. Keeps the passthrough inputs, and respects hidden inputs and custom names ([example][ltvinputs]).
3. Sends `ACTION_VIEW` on [`TvContract.buildChannelUriForPassthroughInput(id)`][tvuri]. The TV's own TV app handles it ([code comment][glassinput]), so do not disable that app. **[C]**

TV makers report inputs differently, for example ports that do not exist. **[C]** ([#695][p695]) On the onn box, the list is probably empty. **[I]**

**What "HDMI input" can mean for the owner**

- *The television switches to the box.* The box does this with CEC [One Touch Play][cecdoc] when it wakes. **[V]** The launcher does nothing for this.
- *The box switches the television to another port* (for example, a console). A normal app cannot send CEC commands: the permission is [only for system or privileged apps][cecperm]. **[V]** Use the TV's remote.

## Casting, voice search, Assistant button, Play Store

| Function | Package to keep on | Need for the stock launcher |
|---|---|---|
| Cast | `com.google.android.apps.mediashell` | None expected. **[I]** |
| Voice / Assistant | `com.google.android.katniss`, `com.google.android.tts` | The system [handles the Assist keys][assist], not the launcher. **[V]** Result pages can depend on the Google TV app. **[I]** ([#82][p82]) |
| Phone remote | `com.google.android.tv.remote.service` | None expected. **[I]** |
| Play Store | `com.android.vending`, `com.google.android.gms` | None expected. **[I]** |

- A Sharp Google TV 14 television with the stock launcher disabled kept the remote, microphone and Cast. **[C]** ([notes][sharp]) This is not the onn box.
- With `launcherx` off, the YouTube button did nothing on a Chromecast. **[C]** ([FLauncher][flauncher], [notes][ccwgtv]) The Input button can also stop. **[C]** ([glass][glassinputkey])
- The onn remote has Assistant, a customizable ★ button, quick-launch, live TV and profile buttons ([guide][qsg]). **[V]** Which ones need `launcherx` is unknown.
- With the override (stock on), quick buttons also stopped for one Google TV Streamer user. **[C]** ([#732][p732])
- You also lose the stock content rows, search pages and profile screens. **[I]**

## After a system update, and if LilyTV crashes

**Update**

- An update can turn the stock launcher on again, or change which HOME apps exist and drop the default. **[C]** ([glass][trouble])
- It can turn the accessibility service off. **[C]** ([glass][trouble])
- So the separate tool needs a "check and apply again" command. **[I]**

**Crash**

- When a non-system home app crashes, Android can [clear its default-home preference][crash]. **[V]** With Projectivy installed, the system should then offer a choice or open it. **[I]**
- If the stock launcher is on, it wins again. **[I]**
- If stock is off and no other launcher is installed, the screen can stay black. Recovery then needs Settings or ADB. **[I]**
- A crash also stops an accessibility service in the same process. **[I]** Run the key service in a separate process.

## Recommendation

1. **LilyTV app:** declare a HOME activity. Include an optional, Home-only accessibility service, off by default, in its own process. When it opens LilyTV, include `CATEGORY_HOME`.
2. **Owner's TV:** first test with the service and the stock launcher on. For daily use, turn off `launcherx` and `setupwraith` with the separate tool, in the safe order, with a restore command.
3. **Safety:** keep Projectivy installed, but with its override off. Keep a tested ADB recovery path until LilyTV is stable.
4. **Debloat list:** protect the packages in the table above.
5. **Home screen:** show the HDMI row only if the device reports an input.

**Decisions for the owner:** (a) accept the loss of some remote buttons and Google TV pages; (b) remove "HDMI inputs" for the onn box; (c) say which onn model (2024 or 2026) it is; (d) say how Projectivy takes Home now.

## Needs a test on the TV

1. Model, build, and the HOME list with priorities (`cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.HOME`).
2. Does the home role alone hold after a restart?
3. Accessibility service: can it be turned on after each install route? Does it survive restart, standby and update?
4. With the service: Home turns the TV on? Stock screen flashes?
5. With stock off: every remote button, Cast, phone remote, voice search and opening a result, Play Store install.
6. Is the TV input list empty?
7. Force a LilyTV crash. What appears? Can you reach Settings and ADB?
8. Remote pairing with setupwraith off.
9. Full restore: both packages, then role.

[roles]: https://android.googlesource.com/platform/packages/modules/Permission/+/b1614631b0e785ac9657e368ec1d10efa30b9735/PermissionController/res/xml/roles.xml#412
[priority]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/ResolveIntentHelper.java#L236
[cap]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/resolution/ComponentResolver.java#L505
[sethome]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/PackageManagerShellCommand.java#L3375
[drop]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/ComputerEngine.java#L3372
[a11ykey]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/core/java/android/accessibilityservice/AccessibilityService.java#L948
[a11ybal]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/accessibility/java/com/android/server/accessibility/AccessibilityServiceConnection.java#L112
[dispatch]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/accessibility/java/com/android/server/accessibility/KeyEventDispatcher.java#L126
[forcestop]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/accessibility/java/com/android/server/accessibility/AccessibilityManagerService.java#L793
[a11yallow]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/accessibility/java/com/android/server/accessibility/AccessibilityManagerService.java#L4095
[restrict]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/pm/InstallPackageHelper.java#L2372
[saw]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/wm/BackgroundActivityStartController.java#L366
[homecec]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/policy/PhoneWindowManager.java#L1675
[assist]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/policy/PhoneWindowManager.java#L4356
[crash]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/am/AppErrors.java#L960
[tvlist]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/media/java/android/media/tv/TvInputManager.java#L1848
[tvuri]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/media/java/android/media/tv/TvContract.java#L486
[cecperm]: https://github.com/aosp-mirror/platform_frameworks_base/blob/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/core/res/AndroidManifest.xml#L1997
[cecdoc]: https://source.android.com/docs/devices/tv/hdmi-cec
[qsg]: https://www.androidtv-guide.com/wp-content/uploads/2025/05/Walmart-Onn-Pro-User-manual.pdf
[glass]: https://github.com/azimamdan/glass-tv-home/tree/de8f5928181a90340d4d9c0b386806f3b1e3d7af
[xiaomi]: https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/examples/xiaomi-mitv-afmu0/debloat.txt#L11-L17
[sharp]: https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/examples/sharp-4t-c65fj1x/debloat.txt#L1-L20
[ccwgtv]: https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/examples/google-chromecast-gtv-4k/debloat.txt#L19
[trouble]: https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/docs/TROUBLESHOOTING.md#L52-L120
[glassinstall]: https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/launcher/build-and-install.sh#L83-L165
[glasskey]: https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/launcher/app/src/main/java/com/gathin/tvhome/HomeKeyService.java#L364
[glassinput]: https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/launcher/app/src/main/java/com/gathin/tvhome/MainActivity.java#L5600-L5620
[glassinputkey]: https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/launcher/app/src/main/java/com/gathin/tvhome/InputKeyService.java#L9-L15
[flauncher]: https://gitlab.com/flauncher/flauncher/-/blob/4930cd738a5ab32967953fe8b12790bc4b452872/README.md
[ltv]: https://github.com/LeanBitLab/LtvLauncher/tree/9bb18b79132e3f7fa8a4d606755adc5134697289
[ltvkey]: https://github.com/LeanBitLab/LtvLauncher/blob/9bb18b79132e3f7fa8a4d606755adc5134697289/android/app/src/main/java/com/leanbitlab/ltvL/LauncherAccessibilityService.java#L44
[ltvboot]: https://github.com/LeanBitLab/LtvLauncher/blob/9bb18b79132e3f7fa8a4d606755adc5134697289/android/app/src/main/java/com/leanbitlab/ltvL/BootReceiver.java#L15
[ltvinputs]: https://github.com/LeanBitLab/LtvLauncher/blob/9bb18b79132e3f7fa8a4d606755adc5134697289/android/app/src/main/java/com/leanbitlab/ltvL/MainActivity.java#L967
[projrepo]: https://github.com/spocky/miproja1
[p82]: https://github.com/spocky/miproja1/issues/82
[p101]: https://github.com/spocky/miproja1/issues/101
[p415]: https://github.com/spocky/miproja1/issues/415
[p489]: https://github.com/spocky/miproja1/issues/489
[p605]: https://github.com/spocky/miproja1/issues/605
[p695]: https://github.com/spocky/miproja1/issues/695
[p732]: https://github.com/spocky/miproja1/issues/732
