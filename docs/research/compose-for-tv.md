# Compose for TV on LilyTV

Sources checked on 31 December 2026. No app was built and no TV was used. This file adds to [technology-and-build.md](https://github.com/azimamdan/LilyTV/blob/research/technology-and-build/docs/research/technology-and-build.md) and corrects it.

## Short answer

- **No blocker.** Use Kotlin + Compose. At least two public Compose launchers are near LilyTV's limits on 32-bit or Android 14 TVs.
- **One condition:** each install must carry a `.dm` profile file. Without it, Android can run LilyTV uncompiled for days. A TV is seldom "idle", so the background compile can be late or not occur.
- **Limits:** keep 1 s, 0.3 s, 5% and 5 MB, but measure them in the compiled state. 75 MB is possible but tight: make it the goal, and fail at 90 MB.
- **Libraries:** `compose-foundation` 1.13.1. Do not use `tv-material` or `tv-foundation`. Set `compileSdk` 37.1; `targetSdk` stays 36.
- **Safe screen:** plain Views in its own process. This works well.
- **Speed test:** yes, but as the first real build step, not as a separate project before the decision.

"Fact" means that a source says it. "Inference" means that it is my conclusion. Most TV figures come from the developers of small projects. They are single-device readings, not independent tests.

## 1. Start speed after a sideload or self-update

### What Android does (facts, from source code)

| Install method | Result just after install |
|---|---|
| APK only (browser, `adb install`, session with APK only) | Not compiled. On Android 14, [no profile means `verify` only](https://android.googlesource.com/platform/art/+/refs/heads/android14-release/libartservice/service/java/com/android/server/art/Dexopter.java) |
| APK + `.dm` in one install session | Compiled during the install: `speed-profile`, reason `install-dm` |
| `cmd package compile -m speed -f <package>` | Compiled at once, but only from ADB. I found no public API for an app to do this |

- Install-time compile with a profile is the default in Android [10](https://android.googlesource.com/platform/build/+/refs/heads/android10-release/target/product/runtime_libart.mk) and [14](https://android.googlesource.com/platform/build/+/refs/heads/android14-release/target/product/runtime_libart.mk) (`pm.dexopt.install=speed-profile`). A TV maker can change it.
- Android 14 does not read the profile inside the APK at install. [New ART code does, but only from Android 15](https://android.googlesource.com/platform/art/+/refs/heads/main/libartservice/service/java/com/android/server/art/Utils.java).
- `profileinstaller` [waits 5 to 6 seconds after the first frame](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/profileinstaller/profileinstaller/src/main/java/androidx/profileinstaller/ProfileInstallerInitializer.java), then writes the profile. It does not compile. The background job does that later.
- The background job [needs an idle and charging device](https://android.googlesource.com/platform/art/+/refs/heads/android14-release/libartservice/service/java/com/android/server/art/BackgroundDexoptJob.java). [Idle needs the screen off or a screensaver](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android14-release/apex/jobscheduler/service/java/com/android/server/job/controllers/idle/DeviceIdlenessTracker.java) for some time.

### TV evidence (facts)

Aerial is a sideloaded Compose TV app. Its [performance report](https://github.com/pengchujin/aerial-tv/blob/a578f0c268e25ca8cb08b87f4cda313c48789cda/docs/PERF-2026-10-30.md) is the best match for LilyTV:

- On a 32-bit Android 14 Xiaomi TV, the background job did not run once in 8 hours of use.
- 64 of 92 user diagnostics showed an uncompiled app.
- Held-button movement had a median frame of 31 ms uncompiled and 15 ms compiled.
- An update session with a `.dm` gave `speed-profile / install-dm` on Android 11 and 14. It was as smooth as a full compile.

[Another TV project](https://github.com/ShontiMedia/ShontiNuvio/pull/257) measured a much larger app on a 32-bit Android 11 box. First screen: 3.1 s with a plain install, 1.2 s with the `.dm`. The install took 69 s, not 22 to 27 s.

### What LilyTV must do

1. Add a baseline profile for the home screen, the grid and focus movement. Library profiles come with Compose.
2. Publish `.dm` files with each release. Gradle makes two: `1/` for Android 9 to 11 and `0/` for Android 12 and later. [A wrong version installs, but does not compile](https://github.com/pengchujin/aerial-tv/blob/a578f0c268e25ca8cb08b87f4cda313c48789cda/docs/PERF-2026-10-30.md).
3. Put `manifest.json` (package name and version code) in each `.dm`. The Xiaomi TV refused a `.dm` without it. Android has a [setting that makes it mandatory](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android14-release/core/java/android/content/pm/dex/DexMetadataHelper.java).
4. In the self-updater, write `base.apk` and `base.dm` to one `PackageInstaller` session. Do not use `ACTION_VIEW`: it carries only the APK. If Android refuses the `.dm`, try again with the APK only. [NuvioTV](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/full/java/com/nuvio/tv/updater/ApkInstaller.kt) does this now.
5. For ADB installs, use [`adb install-multiple app.apk app.dm`](https://developer.android.com/topic/performance/baselineprofiles/manually-create-measure), with matching names.
6. In the release test, check `dumpsys package dexopt` for `speed-profile`.

**First start after an update (inference):** with the `.dm`, the code is compiled before the first start. The update takes longer. Without it, the first start is the slowest one. A person who installs the first APK from a browser gets the slow state until the next update, unless LilyTV installs itself again with the `.dm`.

## 2. Speed and memory evidence

### TV: Compose launchers and apps (facts)

| Project | Device | Figures |
|---|---|---|
| [JohanDevl/tv-launcher](https://github.com/JohanDevl/tv-launcher/blob/6a69774aa85a4133858cc0406d8968645cbe03c0/README.md) | Philips, armv7, 2 GB, Android 12 | Cold start about 1.0 s, about 56 MB PSS, one run each, fully compiled |
| [Backdrop Launcher](https://github.com/JohninNL1/Backdrop-Launcher/blob/193ffa66c8cc822dff907e95d789b2c180ace6c0/docs/development/compose-production-validation.md) | TCL, Android 14 | 76 to 77 MiB PSS with "Continue watching". Projectivy on the same TV: 87 to 92 MiB. Content was different |
| [azagramac/androidtv-launcher](https://github.com/azagramac/androidtv-launcher/blob/9b6267432dd1a431cef0eabd64a0d9d83a906839493ce7ec7790045c00831242/docs/ARCHITECTURE.md) | Nokia 8010, Android 14, 4 GB | Cold start 294 to 375 ms to window focus; 2.6 to 4.4% janky frames |
| [margantcovka/androidtv-launcher](https://github.com/margantcovka/androidtv-launcher/blob/4a8b0a5ce1e16479088b8c2e452dabdcafc1f50f/README.md) | "Weak TV" | Late frames fell from about 99% to about 3% after drawing changes and a full compile |

Results against Compose, or against careless Compose:

- [MonLauncher](https://github.com/monfbull/MonLauncher/issues/6) on an onn 4K Plus: 18% janky frames. Suspected causes: live blur shadows, offscreen layers, and recomposition on each animation frame. Not profiled.
- [mitv-launcher](https://github.com/AbhijotSingh2B/mitv-launcher/blob/7eabb849e62a413d52c9749637cd70c4bbf1e869/README.md): the slowest 5% of home-row frames take 73 ms or more. It draws rich live backgrounds.
- [Silo](https://github.com/Silo-Server/silo-android/pull/1642) on a Shield: 28 to 32% late frames in a large app, even when compiled.

[onn6x](https://github.com/drifftr6x/onn6x) is a Compose launcher made for the onn. 4K Pro. It runs there, but I found no published speed figures.

**A Views app is not automatically small in memory (fact):** [tv-vibehack](https://github.com/briansilah/tv-vibehack/pull/11), a 248 KB Views launcher, used 73 to 94 MB PSS on a TCL TV. It also had 0% janky frames and a 368 ms cold start after its fixes. Its author saw PSS change by about 10 MB between runs.

### Phone evidence (facts, keep separate)

- [Google's benchmark](https://developer.android.com/develop/ui/compose/performance/herobenchmark), Pixel 6, fully compiled: full display 203 ms with Compose 1.13 and 180 ms with Views. Scroll jank is equal since Compose 1.9.
- [Startup profiles](https://developer.android.com/topic/performance/baselineprofiles/dex-layout-optimizations) usually give 15 to 30% more start speed than baseline profiles alone.

**Not found:** an official Google case study with Compose TV figures on 32-bit hardware, or a matched Compose and Views test on one TV.

### Inference

Drawing style and compile state change the result more than the toolkit does. LilyTV's flat black look is a good fit: no blur, no shadows, no glow. Rules:

- Read animation values in `graphicsLayer {}` or in draw code, not in composition.
- Draw the dot matrix once per change and cache it (`drawWithCache`). Do not draw hundreds of dots on each frame.
- Decode posters at their display size, and cap the image cache.
- Avoid `CompositingStrategy.Offscreen`.

## 3. Limits

| Limit | Draft | Proposal | Basis |
|---|---|---|---|
| Cold start to usable | 1 s | **1 s, compiled.** No hard limit for an uncompiled first start | 0.3 to 1.0 s in two Compose launchers |
| Home press | 0.3 s | **0.3 s** | No Compose figure found. A Views launcher needs about 0.05 s |
| Memory, all processes | 75 MB | **Goal 75 MB, fail above 90 MB.** Median of 5 readings, and not above Projectivy in the same session | 56 and 76 to 77 MB with Compose; run-to-run change of about 10 MB. 90 is my judgement |
| Late frames | 5% | **5%, compiled** | 3 to 4% in two careful launchers; 18% in a careless one |
| Release APK | 5 MB | **5 MB** | Table below |

One reading of Projectivy is not a stable base: another TV gave 87 to 92 MiB. Compare both launchers in one session.

Real release APK sizes (facts, from the GitHub release files):

| App | Size |
|---|---|
| [beam-launcher 1.0.2](https://github.com/tonisaf/beam-launcher/releases/tag/v1.0.2) (foundation only) | 1.06 MB |
| [vane 1.1.0](https://github.com/sachesi/vane/releases/tag/v1.1.0) (tv-material) | 1.40 MB |
| [margantcovka 0.3.0](https://github.com/margantcovka/androidtv-launcher/releases/tag/v0.3.0) (foundation only) | 1.92 MB |
| [JohanDevl 0.2.0](https://github.com/JohanDevl/tv-launcher/releases/tag/v0.2.0) (tv-material) | 2.09 MB |
| [couchy-launcher 1.0.6](https://github.com/conreo/couchy-launcher/releases/tag/v1.0.6) | 2.28 MB |
| [onn6x 1.1.1](https://github.com/drifftr6x/onn6x/releases/tag/v1.1.1) (tv-material, OkHttp) | 2.87 MB |

Inference: LilyTV will be 1.5 to 3 MB. An image library or a web server (Ktor) adds to this.

## 4. Versions and known focus bugs

- **Compose:** [1.13.1 is stable](https://developer.android.com/jetpack/androidx/releases/compose), December 2026.
- **`tv-material`:** [1.1.0 is stable](https://developer.android.com/jetpack/androidx/releases/tv), May 2026.
- **`tv-foundation`:** 1.0.0 is stable, but [its lazy lists are removed](https://developer.android.com/jetpack/androidx/releases/tv). The library itself is not marked deprecated. Use the [standard `LazyRow` and `LazyVerticalGrid`](https://developer.android.com/training/tv/playback/compose/lists).

**Correction to the earlier research (facts, from the library files):**

| Compose foundation | minSdk | Minimum `compileSdk` | Minimum Gradle plugin |
|---|---|---|---|
| [1.11.4](https://dl.google.com/dl/android/maven2/androidx/compose/foundation/foundation-android/1.11.4/foundation-android-1.11.4.aar) | 23 | 35 | 8.6 |
| [1.12.1](https://dl.google.com/dl/android/maven2/androidx/compose/foundation/foundation-android/1.12.1/foundation-android-1.12.1.aar) | 23 | 37.0 | 9.1 |
| [1.13.1](https://dl.google.com/dl/android/maven2/androidx/compose/foundation/foundation-android/1.13.1/foundation-android-1.13.1.aar) | 24 | 37.1 | 9.1 |

So `compileSdk` 36 blocks current Compose. Set `compileSdk` 37.1 and keep `targetSdk` 36. The new local-network permission depends on `targetSdk`, so it does not apply (inference). `minSdk` 29 is fine.

**Focus bugs:**

- `focusRestorer` could fail to restore focus after repeated saves. [Fixed in 1.12](https://developer.android.com/jetpack/androidx/releases/compose-ui). This is a reason not to stay on 1.11.
- Focus was lost in reused list items. [Fixed in 1.11](https://developer.android.com/jetpack/androidx/releases/compose-ui).
- A scroll animation to a focused item could continue without end on Android TV. [Fixed only in 1.14 alpha](https://developer.android.com/jetpack/androidx/releases/compose-foundation). If LilyTV uses its own `BringIntoViewSpec`, round the target to full pixels (inference).
- Open sample report: [Up skips a row on an onn 4K Pro](https://github.com/android/tv-samples/issues/220), but not on the emulator. A different [report](https://github.com/android/tv-samples/issues/209) says that Back focuses the item before the correct one. No confirmed cause in either report.
- I could not read the Google issue tracker (it needs a sign-in). There can be more open bugs.

**Best method:** give each item a stable `key`; `focusRestorer` [needs it since 1.9](https://developer.android.com/jetpack/androidx/releases/compose-ui). Put [`focusRestorer()` on each lazy row](https://developer.android.com/develop/ui/compose/touch-input/focus/focus-restoration). A plain `Row` also needs `focusGroup()`. Test rows with the real remote. Use a plain `Row` for the short favourites row, because it has fewer moving parts (inference).

## 5. Is tv-material necessary?

**No.** `foundation` has `clickable`, `focusable`, lazy lists, focus restoration, `BasicText` and Canvas.

- Fact: Aerial, beam-launcher and margantcovka ship TV interfaces without it.
- Fact: azagramac [replaced the `tv-material` `Surface` with a plain `Box`](https://github.com/azagramac/androidtv-launcher/blob/9b6267432dd1a431cef0eabd64a0d9d83a906839493ce7ec7790045c00831242/docs/ARCHITECTURE.md) as part of its speed work.
- Inference: the size gain is small, because R8 removes unused code. I found no measured figure. The real gain is less code to override for a custom look.
- Cost: LilyTV must write its own focus style, switch and dialog. That is a small set.

## 6. Safe screen

**Use plain Views in a second process (`android:process=":safe"`).** Android [supports this for each activity](https://developer.android.com/guide/components/processes-and-threads). Compose does not prevent it.

- A [content provider runs in one process by default](https://developer.android.com/guide/topics/manifest/provider-element). So the AndroidX start-up code does not run in `:safe` (inference).
- `Application.onCreate` runs in both processes. Keep it almost empty, and start nothing else when the process is `:safe`.
- Count a start attempt before the Compose code loads. The best place is `Application.attachBaseContext`, because it runs before content providers. Clear the count when the home screen is usable (inference).
- Use a platform `Activity`, not `ComponentActivity`. Use no image library, network, database or custom font.
- Both processes share one APK. A damaged APK or a crash in `Application` stops both. Keep the ADB recovery steps.
- Memory: `:safe` runs only after failures, so it normally adds nothing. Stop the main process when it opens.

## 7. Tests

**They work (facts from public code):**

- [Silo](https://github.com/Silo-Server/silo-android/blob/2990e41cb5b58af582b45088259e81f0200dcd1b/androidTvApp/src/androidUnitTest/kotlin/org/siloserver/silo/tv/ui/shell/TvTopMenuBarFocusTest.kt) tests D-pad focus in Robolectric with a `television` screen setting.
- [NetPulse](https://github.com/grandall95/NetPulse/blob/9830e9a009bdca3aa89382574424c502fa7c17ec/app/src/testDebug/java/page/gagerandall/netpulse/TelevisionNavigationScreenshotTest.kt) takes Roborazzi pictures of Compose TV screens.
- [Robolectric 4.18.1](https://github.com/robolectric/robolectric/blob/robolectric-4.18.1/robolectric/src/main/java/org/robolectric/plugins/DefaultSdkProvider.java) supports Android 10 to 17. Android 16 and 17 need Java 21.

Use `@GraphicsMode(NATIVE)` for pictures. These tests cannot show real speed, and the onn-only focus report above shows that the emulator can miss focus bugs. An emulator without a GPU also [misses most frame limits](https://github.com/viptv-org/app/pull/1710), so do not measure smoothness on GitHub Actions.

## 8. Is a speed test on the TV worthwhile now?

**Yes, as the first build step.** The evidence is strong enough to choose Compose now. Build the real home screen skeleton (clock, one app row, one poster row, release build, `.dm`), not a throwaway app. Then measure on the TV.

| Result after normal fixes | Action |
|---|---|
| Within the limits in section 3 | Continue |
| `.dm` does not give `speed-profile` on the onn. | Keep Compose. Compile through ADB on this TV, and find a method for other users |
| Compiled cold start above 1.5 s, memory above 110 MB, or late frames above 10% | Change to Views while little code exists |

The last row is my judgement. It leaves space between "tune it" and "wrong tool".

## Not proven

1. That the onn. 4K Pro accepts a `.dm` from LilyTV's own updater and compiles from it.
2. How frequently this TV is idle enough for the background compile.
3. Compose speed and memory on the onn. 4K Pro itself. No published figures found.
4. Home-press time with Compose.
5. The cause of the "Up skips a row" report on the same TV model.
