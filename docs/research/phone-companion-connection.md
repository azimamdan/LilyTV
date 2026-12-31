# Phone companion connection

Research for [issue #8](https://github.com/azimamdan/LilyTV/issues/8). Checked on 2026-12-31. Nothing here was tested on a device.

## Short answer

- Use a web page that the TV serves over local HTTP. It works on iPhone and Android, needs no server and no internet.
- It is not encrypted, and it is not a full installable app. Another person on the home network can read or change the traffic.
- If you do not accept this, the best candidate is a hosted app that connects with WebTransport. It needs a test first.
- Most features are possible. Arrows, OK, Back, Home and text need special access.
- Version 1 needs no open network port. It needs a clean internal design.

Marks: **[V]** verified in the linked source. **[I]** my inference. **[T]** needs a test.

## Browser rules

**Secure context**

- [V] A local IP address over HTTP is not "potentially trustworthy". Only HTTPS and similar schemes, and the device's own loopback addresses, are ([Secure Contexts](https://w3c.github.io/webappsec-secure-contexts/#is-origin-trustworthy)).
- [V] So the TV page has no service worker ([Service Workers](https://w3c.github.io/ServiceWorker/#secure-context)), no `crypto.subtle` or `randomUUID` ([Web Crypto](https://w3c.github.io/webcrypto/)) and no live camera ([Media Capture](https://w3c.github.io/mediacapture-main/)).
- [V] Chrome installs a PWA only from HTTPS ([install criteria](https://web.dev/articles/install-criteria)).
- [V] Safari on iOS 26 opens any site added to the Home Screen as a web app by default, with no manifest or service worker ([WebKit](https://webkit.org/blog/17333/webkit-features-in-safari-26-0/)).

**HTTPS page to HTTP TV (mixed content)**

- [V] Browsers block this request by default ([Mixed Content](https://w3c.github.io/webappsec-mixed-content/#should-block-fetch)).
- [V] Chrome 142 and later, on desktop and Android, allows it after a "local network" permission prompt, for private IP addresses, `.local` names, or `fetch` with `targetAddressSpace: "local"` ([Chrome](https://developer.chrome.com/blog/local-network-access), [status](https://chromestatus.com/feature/5152728072060928), [spec](https://wicg.github.io/local-network-access/)). Chrome 145 split the permission in two ([entry](https://chromestatus.com/feature/5068298146414592)). Chrome 147 added WebSockets and WebTransport ([WebSockets](https://chromestatus.com/feature/5197681148428288), [WebTransport](https://chromestatus.com/feature/5126430912544768)). WebRTC has no release version yet ([entry](https://chromestatus.com/feature/5065884686876672)).
- [I] Safari has no such exception. Chrome's post warns that browsers without it still block these requests. WebKit supported the older proposal ([position 163](https://github.com/WebKit/standards-positions/issues/163)) and has given no position on the current one ([position 520](https://github.com/WebKit/standards-positions/issues/520)). So a hosted app cannot call an HTTP TV from an iPhone.

**HTTP page from the TV**

- [V] A page that calls its own origin does not trigger the Chrome prompt ([spec](https://wicg.github.io/local-network-access/)).
- [V] Chrome 154's HTTPS-first default warns for public sites, not for private addresses ([Google](https://security.googleblog.com/2025/10/https-by-default.html)).

## Connection options

Table cells are my inference unless they have a link or repeat a sourced fact.

| Option | iPhone / Android | Cost | Privacy and safety | Reliability | Offline (no internet) |
|---|---|---|---|---|---|
| A. Page served by TV, HTTP | Yes / Yes | None | Stays at home. Not encrypted | High; breaks if the TV address changes [I] | Works |
| B. Hosted PWA + relay | Yes / Yes [I] | A server to run and keep [I] | HTTPS. The relay sees data unless you add end-to-end encryption [I] | Depends on the relay [I] | Fails |
| C. Hosted PWA + WebRTC | Likely / Likely [T] | A signalling server; WebRTC does not supply one ([WebRTC](https://w3c.github.io/webrtc-pc/)) | Encrypted, direct [I] | Local address hiding with `.local` names can break discovery ([draft](https://datatracker.ietf.org/doc/html/draft-ietf-mmusic-mdns-ice-candidates)) [T] | New connections fail [I] |
| D. Local certificate, public CA | Yes / Yes [I] | Domain, DNS service and certificate server [I] | Encrypted | Renewal needs internet; some routers block the DNS answer [I] | Works until the certificate expires [I] |
| D2. Local certificate, self-signed | Poor | None | Warnings or manual trust | Poor | Works |
| E. Hosted PWA + WebTransport with certificate hash | iOS 26.4+ / Yes [T] | Free static hosting is possible ([GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/what-is-github-pages)) | Encrypted, direct | New and not tested | Works if the app is cached [T] |
| F. Hosted PWA + direct HTTP | No / Yes | Static hosting | Not encrypted | Permission prompt | Works if cached [I] |

**About D.** [V] Public authorities must not issue certificates for private IP addresses or internal names ([CA/B rules](https://github.com/cabforum/servercert/blob/516bc788f226cd5fdd93db03c5970d9131fb13bb/docs/BR.md)). A public domain name must point to the TV, as Plex did ([description](https://words.filippo.io/how-plex-is-doing-https-for-all-its-users/)). Never put a shared private key in the APK; the certificate can be revoked ([Let's Encrypt](https://letsencrypt.org/docs/certificates-for-localhost/)). Each TV needs its own certificate, under [rate limits](https://letsencrypt.org/docs/rate-limits/) and [shorter lifetimes](https://letsencrypt.org/2025/12/02/from-90-to-45). On iPhone, a manually installed root also needs a manual trust switch ([Apple](https://support.apple.com/en-us/102390)).

**About E.** [V] A page can trust a self-signed TV certificate if it knows its hash. The certificate must be valid for two weeks at most, and ECDSA must be supported ([WebTransport](https://w3c.github.io/webtransport/#custom-certificate-requirements)). The compatibility table lists this in Chrome 100 and Safari 26.4 ([data](https://github.com/mdn/browser-compat-data/blob/07742e70b6e93d318c2e3b3664b008c2a49cc516/api/WebTransport.json)). [I] LilyTV needs an HTTP/3 server library, hash rotation, and a new scan when a phone has an old hash. The QR code can carry the first hash.

## Pairing and removal

[I] Proposed method for option A:

1. The TV owner opens "Add phone". Only then does the TV accept pairing.
2. The TV shows a QR code with its address and a random one-time code in the URL fragment (`#`). The code expires after 2 minutes and works once. Limit wrong tries.
3. The phone camera opens the page. The page sends the code.
4. The TV shows the phone's name. The owner presses OK on the TV remote.
5. The TV gives the phone a long random token and keeps only its hash. The phone sends it in a header, not a cookie.
6. "Paired phones" on the TV lists each phone, with "Remove" and "Remove all". Removal deletes the hash and closes open connections.

The server must also check the `Host` and `Origin` headers, send no open CORS header, limit upload size and type, and run only when the companion is on. Safari has no local network prompt, so the TV must not rely on the browser to stop other websites.

**Risks of HTTP.** Anyone who can watch or redirect Wi-Fi traffic can steal the token, read typed text and photos, or change the page ([Google](https://security.googleblog.com/2025/10/https-by-default.html) notes that such an attacker must be on the local network). Encryption written in the page does not fix this, because the attacker can change the page. Tell users: do not type passwords, and use a trusted network.

[I] A new TV address gives a new web origin, so the phone must pair again. A fixed address in the router prevents this. An iPhone Home Screen app can need its own pairing.

[glass-tv-home](https://github.com/azimamdan/glass-tv-home/blob/de8f5928181a90340d4d9c0b386806f3b1e3d7af/launcher/app/src/main/java/com/gathin/tvhome/WallpaperUploadServer.java) (MIT) shows a QR code and accepts photo uploads with a small HTTP server. [I] Use it as a transport example only.

## Features

| Feature | Status | Access and limits |
|---|---|---|
| Edit the home screen | **Possible** | LilyTV's own data. No permission |
| Open apps | **Possible** | LilyTV must be the default home app |
| Volume | **Possible** [T] | `AudioManager`, no special permission |
| Play / pause media | **Possible** [T] | Media key event |
| Send wallpapers or photos | **Possible** | Upload into LilyTV's storage |
| Basic TV status | **Possible** | Volume, storage, LilyTV state |
| Search for a film, open in Nuvio | **Possible** [T] | Needs a film catalogue source and Nuvio |
| Arrows, OK | **Possible with special access** | Accessibility service, Android 13+ |
| Back, Home | **Possible with special access** | Accessibility service |
| Type text | **Possible with special access** | Accessibility input method (13+) or a LilyTV keyboard |
| Current app | **Possible with special access** | Usage access |
| What is playing | **Possible with special access** | Notification access |
| Sleep | **Possible with special access** [T] | Accessibility "lock screen" |
| Raw key injection by LilyTV | **Not possible** | System signature permission |
| Wake a sleeping TV | **Not promised** [T] | Depends on the device keeping its network on |

Sources for the table:

- [V] Android 14 lets the home app start activities from the background ([AOSP](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/core/java/com/android/server/wm/BackgroundActivityStartController.java#219)). Enabled accessibility services also get this ([AOSP](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/accessibility/java/com/android/server/accessibility/AccessibilityServiceConnection.java#112)). Other apps need an [exception](https://developer.android.com/guide/components/activities/secure-bal). To list TV apps, declare [package queries](https://developer.android.com/training/package-visibility).
- [V] Back and Home exist since API 16, lock screen since 28, D-pad and OK since 33; menu and play/pause global actions need 36 ([AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService)). Android sends the D-pad actions as key events ([AOSP](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/services/accessibility/java/com/android/server/accessibility/SystemActionPerformer.java#311)). There is no long-press action.
- [V] Since API 33 an accessibility service can insert text and send keys to the focused text field ([InputConnection](https://developer.android.com/reference/android/accessibilityservice/InputMethod.AccessibilityInputConnection)). `INJECT_EVENTS` is signature-only ([AOSP](https://android.googlesource.com/platform/frameworks/base/+/299fe6f5d6fc6f1af7c3411dcf4e5efdf7217368/core/res/AndroidManifest.xml#4719)).
- [V] Volume calls have no effect on fixed-volume devices; media key events are public ([AudioManager](https://developer.android.com/reference/android/media/AudioManager)). [I] A TV box can control the TV volume by HDMI or infrared, so results can differ.
- [V] Current app needs [usage access](https://developer.android.com/reference/android/app/usage/UsageStatsManager). Media sessions need an enabled notification listener ([MediaSessionManager](https://developer.android.com/reference/android/media/session/MediaSessionManager#getActiveSessions(android.content.ComponentName))).
- [V] Android 13+ can restrict accessibility for some installed apps until the user allows it ([Google](https://support.google.com/android/answer/12623953)). [T] LilyTV comes from GitHub, so check this on the TV.

**Nuvio.** [V] NuvioTV accepts `nuvio://` links ([manifest](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/AndroidManifest.xml#L92-L99)). Its [parser](https://github.com/NuvioMedia/NuvioTV/blob/3fddb1848eb821abe51a444f8d6f880947455d54/app/src/main/java/com/nuvio/tv/core/deeplink/DeepLinkParser.kt#L27-L51) opens a title page from forms such as `nuvio://movie/<id>`, `nuvio://series/<id>` and `nuvio://tmdb/movie/<id>`. It has no search link. So the companion searches a catalogue itself, then sends the title link. Nuvio [documents these links](https://nuvio.tv/docs/deep-links) for use by other apps. They can still change.

**Other route: Android TV Remote protocol.** [V] The unofficial [androidtvremote2](https://github.com/tronikos/androidtvremote2/blob/387de891bd7d0cacf44ede7841470db153c53009/src/androidtvremote2/androidtv_remote.py#L62-L135) library pairs with a code from the TV screen, uses ports 6466 and 6467, sends keys, text and app links, and reads volume and current app. [T] I found no source that says an app can connect to its own TV this way. If it works, it can replace the accessibility service and usage access. Google can change the protocol.

## What version 1 must have

[I]

1. One internal command layer (open app, change favourites, set wallpaper). The TV screens use it now; the companion uses it later.
2. Home layout and wallpaper stored as data, so the screen updates when the data changes.
3. LilyTV as the real default home app. A workaround that only catches the Home button loses the background-start exception.
4. A place in Settings for "Phone companion". No server or open port yet.
5. A fixed app ID and signing key, so the 1.1 update keeps data.
6. Note for later: apps that target Android 17 (API 37) need `ACCESS_LOCAL_NETWORK`, also to accept connections ([Android](https://developer.android.com/privacy-and-security/local-network-permission)).

## Recommendation

Use **option A** for 1.1. It is the only option that works well with no outside service and no new browser function. It meets the map's "simple web page from the TV is acceptable".

Keep the messages separate from the transport, so option E can be added later. Do not build a relay.

For remote control, first test the Android TV Remote protocol against the accessibility service. Ask for special access only when the user turns on that function. The other features must work without it.

## Needs a test on the TV or phones

1. iPhone Safari and Android Chrome: QR scan, open the HTTP page, add to Home Screen, photo upload, pairing kept after restart.
2. TV: open apps from a network command while another app is in front.
3. TV: enable a sideloaded accessibility service (restricted settings); test D-pad, OK, Back, Home and text in Nuvio, YouTube and system settings.
4. TV: Android TV Remote protocol from an app on the same TV.
5. TV: volume with the real HDMI and remote setup; sleep and wake.
6. TV: whether usage access and notification access have a settings screen.
7. TV: `nuvio://` links with Nuvio closed, open, and on its profile screen.
8. Server still answers after hours in other apps and after standby.
9. Option E only: iOS 26.4+ and Android Chrome with a hash certificate, a local IP address, the permission prompts, and offline start.
