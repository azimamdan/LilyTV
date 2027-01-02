# LilyTV specification

**Status: approved by the owner on 2027-01-01.** Nothing is built yet.

This file says what we build, in which order, and how we know that it is good. It covers three things:

1. the **debloat tool**, a script that turns off unwanted apps on a Google TV and can restore them
2. **LilyTV version 1**, a quiet home screen for Android TV
3. the **companion**, a web page from the TV for phones, in version 1.1

## 1. How to use this file

Read it with these files. This file does not repeat them.

| File | Is the source for |
|---|---|
| [`DESIGN.md`](../DESIGN.md) | Look, sizes, focus, remote, components, text style |
| [`docs/adr/`](adr/) | Why: [Compose and the safe screen](adr/0001-compose-with-views-safe-screen.md), [signing](adr/0002-owner-signs-releases-offline.md), [companion page](adr/0003-companion-is-a-page-from-the-tv.md) |
| [`GLOSSARY.md`](../GLOSSARY.md) | Words with one meaning |
| [`AGENTS.md`](../AGENTS.md), [`SECURITY.md`](../SECURITY.md) | Rules for work, for live TVs and for private data |

The tickets contain the details, screen texts and sources. Section 3 links the exact answer for each subject.

**If two sources disagree, this order applies:** this file, then the ADRs and `DESIGN.md`, then the newest ticket answer. Section 11 lists the disagreements that we already corrected.

**To change a decision,** change it here, or in the file that is its source, in the same pull request as the code.

"The TV" is the owner's onn. 4K Pro of the first generation (2024): brand `onn`, code `SNA`, chip S905X4, Android TV OS 14. Its stock launcher is already off and Projectivy is the home app. Tests that change it need a plan and "proceed" from the owner.

## 2. What people get

- A black, quiet home screen with a greeting, a small dot clock, "Continue watching" and up to 12 apps.
- It operates without Nuvio, without a network, without an account and without advertising.
- All other apps in one list with names.
- A first start of three to five steps. Each step has "Skip".
- Updates that install in standby. They never interrupt a film.
- A way back if LilyTV fails.
- From version 1.1: a phone can edit the home screen, open apps and find a film for Nuvio.

The household shares one home screen. The target is the TV. Other Google TVs with Android 10 or newer are best effort. All names and titles in tests and images are invented.

## 3. Where the details are

| Subject | Answer |
|---|---|
| Debloat lists, order and checks | [#9](https://github.com/azimamdan/LilyTV/issues/9#issuecomment-8273889897) |
| Debloat tool | [#10](https://github.com/azimamdan/LilyTV/issues/10#issuecomment-8253284817) |
| "Continue watching" | [#11](https://github.com/azimamdan/LilyTV/issues/11#issuecomment-8246460602) |
| Home button, permissions, way back, HDMI inputs | [#12](https://github.com/azimamdan/LilyTV/issues/12#issuecomment-8244943116) |
| Technology, tests, limits | [#13](https://github.com/azimamdan/LilyTV/issues/13#issuecomment-8245466750). The first answer on that page is replaced |
| Home screen and safe screen | [#14](https://github.com/azimamdan/LilyTV/issues/14#issuecomment-8247813444) |
| All apps, settings, first start, greeting, special days | [#20](https://github.com/azimamdan/LilyTV/issues/20#issuecomment-8248557526) |
| Signing, releases, updates | [#15](https://github.com/azimamdan/LilyTV/issues/15#issuecomment-8249343389) |
| Companion features, pairing, security | [#16](https://github.com/azimamdan/LilyTV/issues/16#issuecomment-8274092369) |
| Companion look | [#17](https://github.com/azimamdan/LilyTV/issues/17#issuecomment-8277582072) |

Research, for facts and sources: [Nuvio](https://github.com/azimamdan/LilyTV/blob/8b0bf1ba60852acf7283b6829ad5f163496f4c04/docs/research/nuvio-content-access.md), [Home button](https://github.com/azimamdan/LilyTV/blob/41a96c7e6ff2c82d4505e5c50e23675915ecfb23/docs/research/home-screen-takeover.md), [debloat](https://github.com/azimamdan/LilyTV/blob/3adecbcf04cd00e53b4255bc615b39b14a688adf/docs/research/reversible-debloat.md), [Compose on a TV](https://github.com/azimamdan/LilyTV/blob/f7cfa7ca70bc9ac6a26ed521f28a2918cc24b1f0/docs/research/compose-for-tv.md), [companion connection](https://github.com/azimamdan/LilyTV/blob/c920e3926be2058d74d8d954462433dbc8891892/docs/research/phone-companion-connection.md). Research does not decide. If it disagrees with an answer, the answer applies.

## 4. Debloat tool

One Python script (3.10 or newer) for Windows, Mac and Linux. It uses the `adb` program that the person installs. It is separate from the LilyTV app and lives in its own folder of this repository.

**Commands**

| Command | Result |
|---|---|
| `show` | Reads the TV and shows what the list would change. Changes nothing |
| `apply` | Shows each change, asks for a typed "yes", saves the state, then turns off one group at a time. After each group: restart, script checks, and questions for the checks by a person |
| `check` | Reads what is on again, for example after a system update |
| `restore` | Puts back the saved state, only for what the tool changed |
| `full-home` | Gives LilyTV the full home screen |
| `restore-home` | The way back: gives Home to another launcher. Needs no saved state |

**Rules**

- It uses only `pm disable-user --user 0`. No root, no uninstall, no deletion of data.
- The two lists in #9 are the content of version 1. Copy them exactly. A line `# com.…` is a choice that is off in the list. The preview shows the choices, and the person turns one on by removing the `#`.
- It can turn off only packages that are in a list, and it refuses the packages in [group C of the research](https://github.com/azimamdan/LilyTV/blob/3adecbcf04cd00e53b4255bc615b39b14a688adf/docs/research/reversible-debloat.md#c-never-touch) always, also if a list names them. To these add LilyTV, LilyTV Test, and the home app, keyboard and accessibility services in use. Only `full-home` may turn off `launcherx` and `setupwraith`.
- A package in the plain "disabled" state cannot be changed by ADB. The tool skips it and says so.
- Model check, saved state, lost file and broken connection: as in #10.
- It promises no speed and no free storage.
- The choices of the owner for the TV are private. They are not in this repository.

**`full-home`**

1. Check that LilyTV is installed and was opened, that a different launcher is installed or the stock launcher can come back, and that no other app's accessibility service catches Home. Projectivy has such a service: the person turns it off first.
2. Show the plan and ask for a typed "yes". The plan says that the settings button of the remote can stop, because on the TV it opens a panel that is part of `launcherx`. Without this button, recovery step 2 is not available.
3. Turn off `setupwraith`, then `launcherx`. Skip what is already off.
4. Give LilyTV the home role, read back which app Android opens for Home, and ask the person to press Home.
5. If a step fails, put back the part that is done.

**`restore-home`** gives the home role to Projectivy if it is installed and the stock launcher is off. Otherwise, or with the option `--stock`, it turns on `launcherx` first and then `setupwraith`.

**Tests:** the script runs against a simulated `adb` program on the three computer systems. The simulated TV has packages in each state, lost connections and wrong models. The tests look at the commands that arrive and at the state after them, not at the inside of the script.

## 5. LilyTV version 1: how it is built

| Part | Decision |
|---|---|
| Language | Kotlin, Jetpack Compose foundation, no `tv-material`. Safe screen: standard Views |
| Android | Minimum API 29, target API 36, compile API 37.1. Do not raise the target to 37 without a plan for the companion |
| App ID | `io.github.azimamdan.lilytv`. LilyTV Test: `io.github.azimamdan.lilytv.test`. They never change after the first release |
| Version | 1.2.3 gives `versionCode` 10203: major × 10000 + minor × 100 + correction |
| Libraries | Compose foundation, and Roborazzi with Robolectric for tests. A new library needs a clear reason in the pull request |
| Code from others | None from glass-tv-home, which is for ideas only, and none from Nuvio, which is GPL-3.0. LilyTV is MIT |
| Languages | English. The greeting and the date also in Malay |

### Parts

- **Entry point.** Opens first. It decides between the home screen and the safe screen with the failure count (see "Failed starts"). It contains almost nothing else, because a fault here stops both.
- **State.** The home row, the settings, the hidden titles and the special days, as data on the TV with one **change number** that increases at each change. Screens follow the data.
- **Commands.** One internal list of actions, for example "add app to home" or "open app". A command checks its own input, gives a clear result, and needs no open screen. All changes to the state go through it. A command can carry the change number that the caller saw, and it is refused if the state is newer.
- **Readers.** The list of apps, the "Watch Next" list, the HDMI inputs, the free space and the version. None depends on a screen. HDMI inputs also have a simulated source, only in tests and in LilyTV Test.
- **Screens.** They show the state and send commands.
- **Update part.** Runs in its own process, so that it can operate when the home screen fails.
- **Safe screen.** Runs in its own process, with no Compose, images, network or shared drawing code.
- **Home button service.** Optional, off at the start, in its own process. It looks only for the Home button.

Version 1 thus contains all that the companion needs later. It has **no open port, no server and no extra permission for the companion**, and other apps cannot call the commands.

### Permissions

| Permission | When |
|---|---|
| Home role | First start, if the stock launcher is off. Also in Settings |
| `READ_TV_LISTINGS` | First start, if Nuvio is installed. Also in Settings |
| Install apps | First start step "Let LilyTV update itself?". Also in "Updates" |
| Accessibility | Only if the person turns on the Home button service in Settings |

Each has a "no" that leaves LilyTV complete. Internet, `REQUEST_DELETE_PACKAGES` and `UPDATE_PACKAGES_WITHOUT_USER_ACTION` need no question. Read the apps with `<queries>`, not with `QUERY_ALL_PACKAGES`. The data of LilyTV does not go to the Google backup.

### Failed starts

- Each time the process of the home screen starts, the entry point saves the count + 1 before any other code loads.
- The count goes to 0 when LilyTV ran for 60 seconds, when another app or standby takes the screen from it normally, and when a new version is installed. Thus, only crashes add up, and not a process that Android stops to get memory.
- If the count is already 3, the safe screen opens in place of the home screen, also after a restart of the TV and also when the person presses Home.
- "Try again" permits one more start. If that fails, the safe screen opens again.
- "Open another launcher" shows the other home apps of the TV. It opens the selected one and does not change the home role. Without another home app, the button does not show.
- "Reset LilyTV" deletes the state, the settings copy and the images. It does not change Android permissions or the home role.
- If LilyTV cannot read its state, it uses the settings copy. If that also fails, the first start opens.

## 6. LilyTV version 1: how it operates

`DESIGN.md` and the tickets in section 3 give the screens. These points complete them.

**Home screen**

- Back never closes the home screen, also if LilyTV is a normal app. The Home button is the way out there.
- If "Skip" is selected for the apps, LilyTV takes six: Nuvio if it is installed, then TV apps that the person installed from A to Z, then TV apps of the system from A to Z. It does not take LilyTV, settings apps or other launchers.
- An uninstalled app leaves the home row. An app that is turned off or that updates at this moment is hidden and keeps its place.
- "All apps" shows each app that has a start icon, but not LilyTV itself. Other launchers are in the list.

**First start**

- The order is: name, apps, updates, "Continue watching", Home button. The last two show only if they apply.
- A step for a permission that LilyTV already has does not show, for example after a reset.
- On Android 10 and 11, the update step has a different text, because Android asks each time. See `DESIGN.md`.

**Home button levels** (the setting "Home button")

1. **App only.** LilyTV opens from the standard home screen.
2. **Home button service.** Home opens LilyTV, the stock launcher stays on. LilyTV does not open by itself after a restart; the person presses Home. Best effort until test T15 passes.
3. **Full home screen.** The home role, with the stock launcher off. This needs the debloat tool and a computer. The TV uses this level.

**No network**

| Part | Without a network |
|---|---|
| Home screen, all apps, settings, first start, greeting, special days, HDMI inputs | Operate as usual |
| Messages | LilyTV shows none about the network. Each app shows its own message. "Android settings" is the first item in Settings, and Wi-Fi is there |
| "Continue watching" | The row stays and uses saved images |
| Updates | State "Could not check". The next try is one day later, or "Check now" |
| Clock | If the time of the TV is earlier than the date when this LilyTV was built, the time is wrong for certain. Then the greeting, the clock and the date do not show until the time is correct. A smaller error is not visible to LilyTV |
| Way back | The safe screen operates, and the settings button of the remote if it opens settings on that TV. Voice and ADB do not |
| Companion, internet absent but Wi-Fi on | All pages operate. "Films" says "The TV has no internet" |
| Companion, TV in no network | Phones cannot connect. "Add a phone" says so and opens Android settings |

**Special days.** The app has dates for the current year and the next four years. Official dates replace calculated ones when they exist.

**HDMI inputs.** They show only on a TV that reports inputs. Until test T22 passes, the release notes say "experimental, not tested on a real television".

**Logs.** They contain no titles, app names, household name, own days, search words or codes.

### Way back if LilyTV fails

| Recovery step | Needs |
|---|---|
| 1. Safe screen | The remote |
| 2. Settings button of the remote, then Apps: open another launcher or uninstall LilyTV | The remote, and a settings button that operates with the stock launcher off. On the TV, a button remapper app gives this (build step 0). On other TVs the button probably does nothing at level 3: use step 3 |
| 3. Hold the microphone button and say "Open Settings" | The remote and a network |
| 4. Disconnect and connect the power, then step 2 or 3 | The remote |
| 5. `restore-home` of the debloat tool | A computer, a network, and debugging that was on before the failure |

The page "If LilyTV stops working" in Settings explains steps 1 to 4, says that the settings button can do nothing when the stock launcher is off, and gives the address of the project page, which explains step 5.

## 7. Updates and releases

The method is in #15 and ADR 0002. In short: GitHub builds and tests, the owner signs offline, the signed file is tested on the TV, and only the owner publishes.

- **Tags:** `v1.2.3` for LilyTV and `debloat-v1.2.3` for the debloat tool. LilyTV looks only at tags that start with `v`. A debloat release is never "Latest".
- **Who gets what:** normally the release that is marked "Latest". With "Get early versions", the highest version, also a pre-release.
- **Each release has** the signed APK, with its own `.dm` files inside, and the release notes of five lines or fewer.
- **Standby** means that the screen is off. The install starts only then, and not while something plays.
- **Google check.** Before the owner signs the first version with the final app ID, the agent reads the Google pages on developer verification again and the owner confirms: no registration. Until that moment, only LilyTV Test goes on a TV. The reason: after the first public install, the limited Google account is probably not possible for this app ID. After that, read the pages before each release.

## 8. Companion, version 1.1

#16, #17, ADR 0003 and the companion part of `DESIGN.md` are complete. These points were open:

- **Port:** always 8425. If another app uses it, LilyTV does not take a different one, because each phone would then need a new pairing. "Phones" says "Could not start. Restart the TV."
- **Edit at the same time:** if the TV has a newer change number, the page loads the new state and says "The home screen changed. Try again."
- **Start of the work:** version 1.0 is "Latest". The owner then makes the free TMDB account, and the key becomes a build secret in GitHub.
- **First work of 1.1:** tests C1 to C4 with a small trial version, before the pages are built. If C1 fails also with a foreground service, or C2 fails, stop and ask the owner.

## 9. Build order

Each step ends with a pull request or more, `verify` passed, and the tests of section 10 that name the step.

| Step | Work | Ready when |
|---|---|---|
| **0. Settings button** | A small repair on the TV, without code. First read and save the setup of the button remapper app. Then turn its service off for a moment and press the button. If the button operates, correct or remove its mapping. If not, map the button to Android settings | T1 passes |
| **1. Base and early check** | Android project, `verify`, GitHub checks, LilyTV Test. The simple home screen: dot clock, one app row, one row of pictures with the grey filter, real focus. A release build with `.dm` on the TV, opened as a normal app | T2 to T4 are measured, and the owner sees the result |
| **2. Debloat tool** | Section 4. It can run at the same time as step 3. It must be ready before step 5. `full-home` and `restore-home` are built and tested on the simulated TV | T5 and T6 pass. Release 1.0.0 of the tool, without `full-home` and `restore-home` |
| **3. Home screen** | Entry point, state, commands, readers, full home screen, "Continue watching", safe screen | T8 to T11 pass |
| **4. Other screens** | All apps, settings, first start, greeting, special days, HDMI inputs | T12 to T14 pass |
| **5. Home button** | Home button service. LilyTV Test gets the home role on the TV. All recovery steps, with a test build that fails on purpose. Do T17 first, with LilyTV as a normal app. Then T7, then the others. Then release the debloat tool with its two home commands | T7 and T15 to T19 pass |
| **6. Updates and release 1.0** | Update part, "Updates" screen, fifth button of the safe screen, signing key and script, workflows, Google check, version 1.0.0 as an early version | T20, T21, T23 to T25 pass |
| **7. Daily use** | 7 days to "Latest", 30 days to "stable", then removal of other launchers by the owner | Limits below |
| **8. Companion 1.1** | Section 8. It can start when 1.0 is "Latest" | C1 to C8 pass |

**First build effort: steps 0 and 1 only.** Stop there. The result decides if Compose stays. Step 2 can start at the same time in its own thread, because it does not depend on the result.

**Result of the early check.** Compose stays if start is 1.5 s or less, memory is 110 MB or less, and late frames are 10% or less, after normal corrections. If one is above, the owner decides again between Compose and Views. All other parts of this specification stay the same. If only the `.dm` is refused, keep Compose, compile through ADB on the TV, and find a method for other people before step 6.

**`verify`.** Step 1 makes `./gradlew verify` (lint, logic tests, screenshot and focus tests, release build without the key) and writes it in `AGENTS.md`. Step 2 adds the tests of the debloat tool to the GitHub checks and its command to `AGENTS.md`.

**Where tests connect.** Logic tests use the commands and read the state after them, with simulated readers. Screen tests use remote button presses and look at the focus and the picture. Do not test the inside of a part.

## 10. Tests and limits

### Limits for each release, on the TV

| Measurement | Limit |
|---|---|
| Start from fully stopped, until the remote operates | 1 s |
| Home press when LilyTV runs | 0.3 s |
| Memory, all LilyTV processes, full home screen open | Goal 75 MB, maximum 90 MB, and not above Projectivy in the same session while it is installed |
| Late frames during focus movement | 5% |
| Size of the APK | 5 MB |

Median of 10 for time, of 5 for memory, with a release build that `dumpsys package dexopt` shows as `speed-profile`. Measure immediately after the install and one day later. The owner can correct the limits one time after step 5. The Home press can be measured only from step 5.

### Test list

"P" is a person with the remote, "A" is the agent through ADB. Nothing in this list has passed yet. A failed test stops its step.

| Test | Step | Pass when | Who |
|---|---|---|---|
| T1 Settings button | 0 | It opens Android settings three times, from the home screen and from an app, and again after a restart. Home still operates | P |
| T2 Speed file | 1 | The TV accepts the `.dm` and shows `speed-profile` | A |
| T3 Early check | 1 | Start, memory and late frames are measured and compared with section 9, with and without the grey filter | A |
| T4 Focus | 1 | 50 presses in each direction with the real remote: no skipped item and no lost focus | P |
| T5 Lists | 2 | `show`, then `apply` group by group. After each group, the checks in #9 pass | A, P |
| T6 Restore | 2 | After `restore`, each package has the state from before. Then `apply` again if the owner wants it | A |
| T7 Home commands | 5 | `full-home` gives Home to LilyTV. `restore-home` gives it to Projectivy, and with `--stock` to the stock launcher. At the end, `full-home` puts LilyTV back, and Wi-Fi, voice and Cast operate | A, P |
| T8 "Continue watching" | 3 | The row agrees with Nuvio of the installed version. An item opens the correct episode with Nuvio closed, open, and with another profile active | P |
| T9 Row changes | 3 | After playback and the next Nuvio home screen, the row is correct when LilyTV opens. Time from the change to the report of Android is written down | A, P |
| T10 Without network | 3 | Each line for version 1 in "No network" that exists at this step, with the network off and after a restart. The rest in step 6 | P |
| T11 Look | 3 | The owner approves the home screen and the movement on the TV. Long titles and other scripts are readable | P |
| T12 Other screens | 4 | Each screen opens, has the correct first focus and a way out. The keyboard of the TV does not cover the text | P |
| T13 Android actions | 4 | Android settings, app info, uninstall, the permission question and the list of home apps open and come back to LilyTV | P |
| T14 Many apps | 4 | With 90 apps in a test build, "All apps" meets the limits for memory and late frames | A |
| T15 Home button service | 5 | With the stock launcher on for the test, Home opens LilyTV, also after a restart. The same after an install from a file, where Android can block the service. If it fails, the release notes say "experimental" and version 1 continues | A, P |
| T16 Home role | 5 | 50 Home presses from five different apps, 10 restarts and 10 standbys, one of them for a night: each one ends at LilyTV | A, P |
| T17 Safe screen | 5 | It opens after three failed starts, also after a restart. All buttons show inside the safe area and operate | P |
| T18 Recovery steps | 5 | Each step in section 6 brings back another launcher or Android settings. Step 5 also operates with LilyTV stopped. Steps 1, 3, 4 and 5 are also enough when the button remapper app is off for the test | A, P |
| T19 Other functions | 5 | Play Store, one voice question, the phone remote, the volume buttons, and one Cast that plays to the end, from an app other than YouTube. Cast from the YouTube phone app is not required on the TV | P |
| T20 Update | 6 | LilyTV Test updates itself in standby as the home app, without a question, keeps the settings, and shows `speed-profile`. Also the second install of the same version | A |
| T21 Bad update | 6 | After a version that fails, the update part finds and installs the correction. A cut of the power during an install leaves a version that starts | A, P |
| T22 HDMI inputs | Later | The list, the names and the opening are correct on a real television. No tester is available now. This does not stop version 1 | P |
| T23 First install | 6 | The steps with the Downloader app operate. On an emulator with Android 10, the update asks and then installs | P, A |
| T24 Signed file | 6 | The exact signed file passes T2, T4, T8, T10, T12 and T16 to T19 again, and the limits for a release | A, P |
| T25 Release path | 6 | A trial in a separate public trial repository shows that an immutable pre-release can become "Latest" later with the same file, and that the owner's script refuses a file with a wrong attestation | A, owner |
| C1 LilyTV stays alive | 8 | The page answers after 4 hours in Nuvio, after standby and after a restart. Memory stays below 90 MB | A |
| C2 Open apps | 8 | A phone opens an app while another app is on the screen | P |
| C3 Real phones | 8 | On an iPhone and on an Android phone: scan from the sofa, pair, close, open the next day, and open from the home screen of the phone. Chrome shows no HTTPS warning that stops the person | P |
| C4 Nuvio links | 8 | A film and a series open with Nuvio closed, open, and on "Who's watching?" | P |
| C5 Port | 8 | Closed without a paired phone, in standby, with "Phones" off, and after the last removal | A |
| C6 Security | 8 | One test for each protection in the security table of #16 | A |
| C7 TMDB | 8 | The terms and logo rules are read again, and they permit a key in a public app | A, owner |
| C8 Phone screen | 8 | The pages are correct on both phones with text at 200% and with the screen reader | P |

After a system update of the TV, do T1, T16 (5 presses, 1 restart) and T19, and run `check`. The [untested] marks in `DESIGN.md` go away when the test of that part passes.

### Daily use, step 7

The days count on the TV, with signed versions of LilyTV and the home role. "Get early versions" is on there. Both counts start on the same day, when 1.0.0 is installed. Days with LilyTV Test do not count.

| | 7 days: "Latest" | 30 days: "stable" |
|---|---|---|
| Serious faults | 0 | 0 |
| Crashes or "not responding" that correct themselves | 2 or fewer | 2 or fewer |
| Use of a recovery step because of a fault | 0 | 0 |
| Correct self-updates | | 1 or more |
| Limits for speed and memory | Pass at the start | Pass again at the end |

- A serious fault starts the count again at day 0, with the corrected version. A new version alone does not.
- The agent reads the crash records of Android through ADB one time each week. LilyTV sends no reports.

**Removal of other launchers.** The owner does it, and no tool does it automatically.

1. The other home apps, but not Projectivy: after T16 to T18 pass with the signed version.
2. Projectivy: after "stable", and after T18 passes with Projectivy turned off. Debugging is on during the removal and for one restart after it.

The stock launcher always stays installed.

**At the end of the development,** the agent reminds the owner to turn off debugging on the TV. Before that, T18 steps 1 to 4 must pass, because ADB is then no longer a way back.

## 11. Corrected disagreements

| Subject | Applies now | Replaces |
|---|---|---|
| TMDB notice | The text in `DESIGN.md` (#17) | #16 |
| Links to Nuvio | `nuvio://tmdb/movie/<id>` and `nuvio://tmdb/series/<id>` (#16) | #4 |
| Phone key | `HttpOnly` cookie (#16) | Header token in the research of #8 |
| UI toolkit | Compose, last answer of #13 | First answer of #13, and #7 |
| First start | Three to five steps (#15) | Two to four (#20) |
| Safe screen | Five buttons (#15) | Four (#12, #14) |
| "launcherx" and "setupwraith" | Off on the TV and for a full home screen. In no debloat list | #6 |
| Companion as a PWA | Page from the TV (#16) | Preference in the map |
| Aim of the debloat tool | Fewer ads and less tracking. No promise of speed or storage (#9, #10) | "Speed first" in the map |
| Home row words | "Home row", "Add to home", "Remove from home" | "Favourite apps" and "Remove from this row" for apps (#14). Titles keep "Hide from this row" |
| Way back | "Recovery step". The settings button is step 2 | "Level" 1 to 5 in #12. "Level" is now only for the Home button |
| App ID | Section 5 | #16 says that it was decided, but no ticket had it |
| Source app of a title | After the episode, if titles come from two or more apps | #11 gave no place |

## 12. Not in this specification

User profiles, one row for each Nuvio profile, widgets, weather, remote control and photos from the phone, typing in other apps, use of the companion away from home, debloat from the companion, a full Malay version, posters in 1.1, and guaranteed support for other TVs. Do not build a part of these in advance. The widget area stays empty.

**Button remapper, after version 1.0.** The owner wants LilyTV to do the work of the button remapper app later: a single, double or long press of a remote button opens an app or a settings page, or does an action. It is a separate function with its own ticket. It probably needs an accessibility service that sees each button press, and that is not tested. Until then:

- The remapper app stays on the TV and controls the settings button. A failure of LilyTV thus does not stop this button.
- The Home button service of version 1 looks only for the Home button.
- The owner removes the remapper app only after the new function passes a test with a LilyTV that fails on purpose.
