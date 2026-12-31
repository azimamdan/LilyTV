# Can LilyTV read "Continue watching" from Nuvio?

Research for [issue 4](https://github.com/azimamdan/LilyTV/issues/4). Checked on 2026-12-31. No device was contacted.

## Short answer

- **Yes, very probably.** Nuvio writes "Continue watching" into the Android TV database. A normal app can read it if the user allows one permission, `READ_TV_LISTINGS`.
- Android shows a normal permission dialog. ADB is a second way to give it. A system app is not necessary.
- LilyTV can open each item in Nuvio. The row contains a ready launch command.
- The limit: the rows change only when Nuvio runs. Progress from a phone does not appear until then.
- We must still test this on the TV.

Labels: **[Source]** = I read it in code or in the owner's documentation. **[Inference]** = my conclusion, not tested.

## 1. What Nuvio publishes

**[Source]** Nuvio writes the same list to two places:

| Place | Content | Code |
|---|---|---|
| Its own preview channel, "Continue watching" | Title, type, backdrop or poster, logo, duration, position, season, episode, episode title, order weight, last engagement time, launch intent, internal ID | [channel manager](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/sync/androidtv/AndroidTvChannelManager.kt#L263) |
| The system Watch Next table | The same, without logo and weight. Type is always "continue" | [program builder](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/recommendations/ProgramBuilder.kt#L26) |

- The list has items in progress and aired "next up" episodes, one per title. It obeys Nuvio's day limit (default 60) and dismissed items. ([sync service](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/sync/androidtv/AndroidTvChannelSyncService.kt#L138), [default](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/data/local/TraktSettingsDataStore.kt#L57))
- "Next up" items have no position or duration. Some synced items have a false duration of 100 000 ms, so only the ratio is correct. Do not show "minutes left" for them.
- Plex items can have no image, because the image needs a token.
- The rows belong to the active Nuvio profile.
- **I found no user setting** to turn the rows on. They need a TV device (leanback feature). Nuvio asks the system to show its channel, but that only matters to the launcher that draws it.

### When the rows change

The latest stable release (1.1.1) and the unreleased `main` branch are different.

- **[Source] 1.1.1:** Nuvio rewrites the rows when it [goes to the background](https://github.com/NuvioMedia/NuvioTV/blob/4cb3e3492a1e17a911702e74926bedecd593edea/app/src/main/java/com/nuvio/tv/core/sync/androidtv/AndroidTvChannelSyncService.kt#L63), and in a [15-minute job](https://github.com/NuvioMedia/NuvioTV/blob/4cb3e3492a1e17a911702e74926bedecd593edea/app/src/main/java/com/nuvio/tv/core/sync/androidtv/TvChannelRefreshJobService.kt#L84).
- **[Source] main:** it rewrites them when Nuvio's [saved list changes](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/sync/androidtv/AndroidTvChannelSyncService.kt#L58). The periodic job is removed. A job still runs after boot.
- **[Source] both:** the player also updates Watch Next, but [not during playback](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/recommendations/TvRecommendationManager.kt#L143). A finished item is removed.
- **[Source]** The jobs read a list saved on the TV. They do not ask the server.
- **[Inference]** Progress from another device appears only after Nuvio has run on the TV.

## 2. Can another app read the rows?

**[Source]** AOSP TvProvider, Android 14:

- `READ_TV_LISTINGS` has protection level [`dangerous`](https://android.googlesource.com/platform/packages/providers/TvProvider/+/a2bc6f2e33002c99176b2b8eccb9f6e3b4f43339/AndroidManifest.xml#23). That is a runtime permission, so a normal app can ask the user for it.
- Without it, an app sees [only its own rows](https://android.googlesource.com/platform/packages/providers/TvProvider/+/a2bc6f2e33002c99176b2b8eccb9f6e3b4f43339/src/com/android/providers/tv/TvProvider.java#1887). With it, a query also returns other apps' rows where `searchable = 1`.
- `searchable` [defaults to 1](https://android.googlesource.com/platform/packages/providers/TvProvider/+/a2bc6f2e33002c99176b2b8eccb9f6e3b4f43339/src/com/android/providers/tv/TvProvider.java#700) for preview and [Watch Next](https://android.googlesource.com/platform/packages/providers/TvProvider/+/a2bc6f2e33002c99176b2b8eccb9f6e3b4f43339/src/com/android/providers/tv/TvProvider.java#764) rows. Nuvio does not set it.
- `ACCESS_ALL_EPG_DATA` is for [system apps only](https://android.googlesource.com/platform/packages/providers/TvProvider/+/a2bc6f2e33002c99176b2b8eccb9f6e3b4f43339/AndroidManifest.xml#46). LilyTV does not need it.
- A normal app cannot send an SQL selection. It must filter the results itself by `package_name`.
- It cannot change or delete Nuvio's rows. "Remove" in LilyTV can only hide an item locally.
- The permission constant is [hidden in the SDK](https://android.googlesource.com/platform/frameworks/base/+/6e47c7075b91983ae501114425ea25e6df7690c8/media/java/android/media/tv/TvContract.java#72). This is why Android's developer pages are a poor guide here.

**[Source]** Open-source launchers use exactly this permission:

- [LineageOS Catapult](https://github.com/LineageOS/android_packages_apps_Catapult/blob/3c70bc9d4828c3c48d34bdabfc6ba275632f1663/app/src/main/AndroidManifest.xml#L28) (a system app, so it gets the permission [by default](https://github.com/LineageOS/android_packages_apps_Catapult/blob/3c70bc9d4828c3c48d34bdabfc6ba275632f1663/app/default_permissions_org.lineageos.tv.launcher.xml#L8)).
- [tv-launcher](https://github.com/nielsvanvelzen/tv-launcher/blob/76f304d6a36846aa059855d1d377c8eafc5f891c/app/src/main/kotlin/nl/ndat/tvlauncher/LauncherActivity.kt#L64) and [LtvLauncher](https://github.com/leanbitlab-org/LtvLauncher/blob/9bb18b79132e3f7fa8a4d606755adc5134697289/android/app/src/main/java/com/leanbitlab/ltvL/MainActivity.java#L214) ask with the normal dialog.
- [Lounge](https://github.com/Gingerbreadfork/lounge/blob/3e422652eeaa908450701b42d482cc1f389a53ae/docs/TV_LISTINGS.md) documents the same filter rule. It also has an ADB `pm grant` path.

Projectivy is closed source. I did not verify how it gets access.

**[Inference]** The onn. 4K Pro can have a changed TvProvider. Only a test can show this.

## 3. How to open an item

### The row's launch intent (best)

**[Source]** Each row has `intent_uri`. It starts Nuvio's [exported](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/AndroidManifest.xml#L87) main activity with extras: content ID, type, video ID, names, images, season, episode, and [`launchMode=stream`](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/recommendations/ProgramBuilder.kt#L226). Nuvio then opens the [source screen for that exact film or episode](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/MainActivity.kt#L1051).

- **[Source]** The intent carries no position. Nuvio's player [reads its own saved progress](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/ui/screens/player/PlayerRuntimeControllerObservers.kt#L548) and resumes. LilyTV cannot choose a resume point.
- **[Inference]** A profile picker can appear first. Playback can start at once or after a source choice, as Nuvio is set.
- These extras are not a documented interface. They can change.
- Safety: any app can write a row. LilyTV must check that the intent's package is the row's package, and remove permission flags and selectors.

### `nuvio://` links (documented)

**[Source]** [Nuvio's deep link page](https://nuvio.tv/docs/deep-links) and [parser](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/deeplink/DeepLinkParser.kt#L9):

| Target | Link |
|---|---|
| Film details | `nuvio://movie/{id}` |
| Series details | `nuvio://series/{id}` |
| TMDB ID | `nuvio://tmdb/movie/{id}` |
| Exact episode, resume point, search | **No link exists** |

The links open the details page and do not start playback. `stremio://` links [only add addons](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/deeplink/DeepLinkParser.kt#L13) in Nuvio TV; they do not open a title.

## 4. Other sources

### Nuvio account API

**[Source]** Nuvio publishes a [public API for third-party clients](https://nuvio.tv/docs/server-api) (version 1.3). It can return watch progress for each profile.

- **Licence and terms:** the docs have the project licence. That does not grant access to the hosted service. The [terms](https://nuvio.tv/terms) permit automation of documented public APIs only.
- **Privacy:** sign-in needs the user's email and password. The token can also write and delete. The docs describe no read-only token and no TV code sign-in.
- **Data:** IDs, season, episode, position, duration and time. **No titles or images.** LilyTV would need a metadata service.
- **Stability:** documented, but Nuvio [can change or end APIs at any time](https://nuvio.tv/terms). Rate limits can apply.
- **Gap:** if the user selects Trakt or Simkl for progress and connects it, Nuvio [does not use its own sync](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/sync/WatchProgressSyncService.kt#L71) for progress.

### Trakt or Simkl

**[Source]** Nuvio itself reads Trakt's [playback endpoint](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/data/remote/api/TraktApi.kt#L121). **[Inference]** LilyTV could do the same, with its own app registration and a user sign-in. It covers only users of that service. I did not check their terms.

### Not useful

**[Inference]** Nuvio's private files are closed to other apps. Its GPL-3.0 code must not be copied into LilyTV.

## Possible methods

| Method | For | Against |
|---|---|---|
| A. Read TV rows | No account, local, includes art and launch intent | One permission; fresh only after Nuvio runs |
| B. Nuvio account API | Fresh across devices | Password on the TV, full-access token, no art |
| C. Trakt or Simkl | Fresh across devices | Only for their users; more setup |
| D. Only open Nuvio | Always works | No "Continue watching" |

## Recommendation

Use **method A**. Use D as the fallback when Nuvio is absent, the permission is refused, or the rows are empty.

1. Ask for `READ_TV_LISTINGS` only when the user turns the row on.
2. Read Watch Next as the main source, because the player also updates it. Use the channel rows to add logos and order. **[Inference]**
3. Accept both package names: `com.nuvio.tv` and [`com.nuvio.app`](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/build.gradle.kts#L200) (Play Store build).
4. Keep one item per title. Hide rows with `browsable = 0` (removed by the user).
5. Do not add methods B or C in version 1.

## Needs a test on the TV

1. Does a test app get the dialog for `READ_TV_LISTINGS` on Android TV OS 14? If not, does `pm grant` work?
2. With the permission, do Nuvio's channel rows and Watch Next rows appear?
3. Which Nuvio version and package is installed?
4. Does the row's intent open the correct episode and resume, from a cold start and a warm start, with one profile and with more profiles?
5. How long after playback does the row change? Is it correct after a restart?
6. Do `nuvio://movie/...` and `nuvio://series/...` open the details page?
7. Does Projectivy hold `READ_TV_LISTINGS`? This is a quick sign that the dialog or grant works.
