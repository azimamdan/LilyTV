# Technology and build location for LilyTV

Ticket: [#7](https://github.com/azimamdan/LilyTV/issues/7). Sources checked on 31 December 2026. No app was built and no TV was used.

## Short answer

- **Technology:** use Kotlin with standard Android Views. Do not use Leanback. This is a recommendation, and the owner decides.
- **Main risk:** Google does not add new features to Views now. The other good choice is Compose for TV.
- **Minimum Android:** Android 10 (API 29). The TV has Android 14.
- **Build:** use GitHub Actions for tests and releases. It is free for this public repository. The devbox can probably build the app, but it cannot run a TV emulator.
- **Web server:** it works with each choice. Start it only when it is necessary.

"Fact" means that a source says it. "Inference" means that it is my conclusion.

## Findings: technology

### Google's direction (facts)

- Views (`android.widget`) and RecyclerView are in [maintenance mode](https://developer.android.com/develop/ui/compose/first): only critical fixes. Google [has no plan to remove them](https://android-developers.googleblog.com/2026/05/android-ui-development-is-compose-first.html).
- Leanback is [deprecated](https://developer.android.com/jetpack/androidx/releases/leanback), and Google [removed its Leanback samples](https://github.com/android/tv-samples/commit/89e2a08a2ed3de296b6a27b893e13a8a62f77b7b).
- Compose for TV is [stable](https://developer.android.com/jetpack/androidx/releases/tv): `tv-material` 1.1.0, May 2026. Standard lazy rows and columns [handle D-pad focus](https://developer.android.com/training/tv/playback/compose/lists).

### Speed and memory (facts)

- In [Google's benchmark](https://developer.android.com/develop/ui/compose/performance/herobenchmark) on a Pixel 6 phone, Compose 1.13 shows the first frame in 148 ms and Views in 153 ms. Full display takes 203 ms and 180 ms. Scroll smoothness is equal. The app was fully precompiled, and it is not a TV.
- Compose is not part of the system, so it needs [profiles to precompile its code](https://developer.android.com/develop/ui/compose/migrate/compare-metrics). Outside Google Play, an app might [not get that benefit until Android optimises it later, probably overnight](https://developer.android.com/topic/performance/baselineprofiles/overview). LilyTV installs from GitHub.
- One author rebuilt a Flutter launcher in Kotlin with Views. [Their figures](https://github.com/LeanBitLab/L2TvLauncher/blob/52aa7e5dea988e8870038c541f4772c4bca9eaf6/README.md#L46-L58) on a 1.5 GB TV: download 18.7 MB to 0.5 MB, memory 88 MB to 59 MB, cold start 0.65 s to 0.35 s. The features also differ.
- For low-RAM TVs, Google sets a [limit of 280 MB](https://developer.android.com/training/tv/playback/memory). A 4K TV with 2 GB or more is usually not in that group. The onn. 4K Pro has [3 GB](https://www.aftvnews.com/walmart-releases-50-onn-4k-pro-streamer-w-32gb-storage-3gb-ram-wifi-6-hands-free-voice-control-and-more/) (news source).
- I found no good comparison of Compose and Views on a TV.

### Real launchers (facts)

| Project | Technology | minSdk |
|---|---|---|
| [glass-tv-home](https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/launcher/app/build.gradle) | Java, Views, RecyclerView | 26 |
| [L2TvLauncher](https://github.com/LeanBitLab/L2TvLauncher/blob/52aa7e5dea988e8870038c541f4772c4bca9eaf6/app/build.gradle.kts) | Kotlin, Views, RecyclerView | 21 |
| [vane](https://github.com/sachesi/vane/blob/ae858eaee539c288efc5cea74d369483e9d4805c/app/build.gradle.kts) | Kotlin, Compose for TV | 26 |
| [LtvLauncher](https://github.com/leanbitlab-org/LtvLauncher/blob/9bb18b79132e3f7fa8a4d606755adc5134697289/pubspec.yaml) | Flutter | 21 |

glass-tv-home also [fails its CI if the APK is over 400 KB](https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/.github/workflows/ci.yml#L51).

### Comparison

| | Kotlin + Compose for TV | Kotlin + Views | Java + Views | Flutter |
|---|---|---|---|---|
| Start time (inference for TV) | Good; slower just after an install | Best | Same as Kotlin Views | Worst |
| Memory and size (inference) | Medium | Low | Low | High |
| Remote focus | Built into lazy lists | Built into the system | Same | Flutter's own system |
| Dot-matrix drawing | Canvas | Canvas | Canvas; glass-tv-home has custom views | Canvas |
| Maturity | Stable, newer | Very mature | Very mature | Mature, not Android-first |
| Future features from Google | Yes | No, critical fixes only | No | Not Google's Android UI path |
| Reuse of glass-tv-home | Wrap or rewrite | Direct (Kotlin calls Java) | Direct | Rewrite |

Leanback is not in the table because it is deprecated.

**Dot matrix (inference):** draw round dots on a Canvas, or use a dot-matrix font. [Doto](https://github.com/google/fonts/tree/d50d12f162efc7bde4ce60f64b03949c56c9f317/ofl/doto) has the open OFL licence. A clock that changes once per minute is cheap with each choice.

## Findings: minimum Android version

- The onn. 4K Pro shipped with Android 12 and [got Android 14](https://9to5google.com/2025/06/03/walmart-onn-4k-pro-android-14-google-tv/) (news source).
- Current Compose libraries need API 23, as the manifest in [`tv-material` 1.1.0](https://dl.google.com/dl/android/maven2/androidx/tv/tv-material/1.1.0/tv-material-1.1.0.aar) shows. An [older Google page](https://developer.android.com/training/tv/playback/compose) still says API 21.
- Google's TV quality rules ask for [`minSdk` 31 or lower](https://developer.android.com/docs/quality-guidelines/tv-app-quality).
- The first 4K Google TV device [shipped with Android 10](https://en.wikipedia.org/wiki/Chromecast) (secondary source).

**Inference:** `minSdk` 29 covers Google TV devices and keeps old-version code small. Use `compileSdk` and `targetSdk` 36. Do not go to 37 without a plan: then [incoming local connections need a new permission](https://developer.android.com/privacy-and-security/local-network-permission).

## Findings: where to build

### Documented needs (facts)

- The current Android Gradle plugin, 9.5, needs [JDK 17, Build Tools 36 and Gradle 9.6](https://developer.android.com/build/releases/agp-9-5-0-release-notes).
- Android Studio needs [8 GB RAM, or 16 GB with the emulator](https://developer.android.com/studio/install). I found no official minimum for a command-line build.
- Gradle's default memory is [512 MB](https://docs.gradle.org/current/userguide/build_environment.html). The launchers above set [2 GB](https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/launcher/gradle.properties#L1), and the Flutter one sets [3 GB](https://github.com/leanbitlab-org/LtvLauncher/blob/9bb18b79132e3f7fa8a4d606755adc5134697289/android/gradle.properties#L19). Kotlin also [starts its own build process](https://kotlinlang.org/docs/gradle-compilation-and-caches.html).

### Devbox

Fact (read on 31 December 2026): 2 cores (4 threads), 8 GB RAM, shared with other work. It has no Java, no Android SDK and no hardware virtualisation (KVM).

**Inference:** it can probably build a small Views app, but slowly. Compose needs more build time and memory. Without KVM, an emulator is not practical.

### GitHub Actions (facts)

- A standard Linux runner for a public repository has [4 cores, 16 GB RAM and 14 GB disk](https://docs.github.com/en/actions/reference/runners/github-hosted-runners), and supports emulator acceleration.
- Standard runners are [free and unlimited for public repositories](https://docs.github.com/en/actions/reference/runners/github-hosted-runners). Larger runners [cost money](https://docs.github.com/en/billing/concepts/product-billing/github-actions).
- Limits: [6 hours per job, 20 jobs at once on the Free plan, 10 GB cache per repository](https://docs.github.com/en/actions/reference/limits). The same page lists 500 MB artifact storage for Free.

**Answer:** GitHub Actions is not mandatory, but it must be the reference build.

## Findings: testing

### Without the TV

- **Unit tests** run on the JVM.
- **Screenshot tests:** [Roborazzi](https://github.com/takahirom/roborazzi) or [Paparazzi](https://github.com/cashapp/paparazzi) draw screens without a device. Google's old [Compose screenshot plugin is not maintained](https://developer.android.com/studio/preview/compose-screenshot-testing).
- [Robolectric does not replace a device](https://developer.android.com/training/testing/local-tests/robolectric).
- **Emulator:** Android TV and Google TV images [exist up to API 36](https://dl.google.com/android/repository/sys-img/google-tv/sys-img2-5.xml). One launcher [runs them on GitHub Actions](https://github.com/CVasilakis/luncher/blob/77bb62d31240290954a86bf2136cf0db8a1eb3d0/.github/workflows/instrumented-tests.yml). It enables KVM and frees disk space first.
- **Emulator limits (inference):** no real HDMI inputs, no onn firmware, no reliable speed or memory figures. Some ARM-only apps might not run.

### With the TV, through ADB

- Android TV 13 or later supports [wireless pairing](https://developer.android.com/tools/adb). The computer and TV must be on the same network.
- ADB can install the app, [measure launch time (`am start -W`)](https://developer.android.com/tools/adb) and take screenshots. [`dumpsys`](https://developer.android.com/tools/dumpsys) reports frame times and memory.

**Signing:** debug keys are [made per computer](https://developer.android.com/studio/publish/app-signing). Inference: a fresh CI runner gets a new key, and the TV then refuses the update. Use one fixed private key, kept as a GitHub secret.

## Findings: local web server for the companion

| Server | Facts | Fit (inference) |
|---|---|---|
| Own code on `ServerSocket` | glass-tv-home [does this](https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/launcher/app/src/main/java/com/gathin/tvhome/WallpaperUploadServer.java#L87) | No dependency, but security code is our risk |
| NanoHTTPD | 51 KB; [last release 2016](https://repo1.maven.org/maven2/org/nanohttpd/nanohttpd/maven-metadata.xml); [used by a launcher](https://github.com/fk0u/once-home/blob/cff1fe3d712b29c5943978d8f0bdd127fd82a0da/launcher/build.gradle#L110) | Small; old maintenance |
| Ktor (CIO engine) | [Maintained](https://repo1.maven.org/maven2/io/ktor/ktor-server-cio-jvm/maven-metadata.xml); core JAR alone is about 1 MB before shrinking | Good with Kotlin; adds size |

- The choice of screen toolkit does not change the server. With Java, Ktor is a poor fit (inference).
- Inference: the server adds memory to the home process. Start it for pairing or an active companion only.
- A home app can [still be stopped under memory pressure](https://developer.android.com/topic/performance/memory-management). Control of the TV while another app is open might need a foreground service.

## Recommendation

1. **Kotlin, standard Views, RecyclerView, custom Canvas drawing.** No Leanback and no Compose.
2. **Why:** the goal is fast and small, the screens are few, and the dot-matrix parts are custom. A Views launcher needs less unbundled code. The speed advantage on this TV is not proven.
3. **Choose Compose for TV instead** if new Google features are more important than the smallest app.
4. **`minSdk` 29, `targetSdk` 36.**
5. **GitHub Actions** for tests and signed releases. Try a devbox build once, for quick ADB work.
6. **Web server:** decide with the companion connection ([#8](https://github.com/azimamdan/LilyTV/issues/8)).

## Needs a test on the TV or the devbox

- Build the same small home screen (clock and one app row) in Views and in Compose. On the TV, compare cold start (just after install and one day later), memory, focus movement and dropped frames.
- On the devbox, measure the time and peak memory of one clean release build.
- Check that the devbox can reach the TV through ADB ([#3](https://github.com/azimamdan/LilyTV/issues/3)).
- Check whether the onn. 4K Pro reports itself as low-RAM, and whether it runs 32-bit apps only. It shipped in [32-bit mode](https://www.aftvnews.com/walmart-releases-50-onn-4k-pro-streamer-w-32gb-storage-3gb-ram-wifi-6-hands-free-voice-control-and-more/). This matters for native code.
- Check how long the launcher and its server stay alive while a video plays.

## New questions for other tickets

- **Signing and releases ([#15](https://github.com/azimamdan/LilyTV/issues/15)):** where is the key, and who keeps a backup?
- **Developer verification (#15):** Google [plans to expand it to all certified devices in 2027](https://developer.android.com/developer-verification). ADB installs [do not need it](https://developer.android.com/developer-verification/guides/faq). Must LilyTV register for family and friends? The same FAQ describes a free account for up to 50 devices.
- **Companion ([#8](https://github.com/azimamdan/LilyTV/issues/8), [#16](https://github.com/azimamdan/LilyTV/issues/16)):** must it work while another app is on the screen?
