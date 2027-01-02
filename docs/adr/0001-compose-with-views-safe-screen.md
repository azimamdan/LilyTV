# Draw LilyTV with Compose, and the safe screen with Views

LilyTV uses Kotlin with Jetpack Compose foundation, because Google adds new features there and each screen needs less code. The safe screen uses standard Android Views in its own process, so it does not depend on Compose. We do not use `tv-material`, because the look is fully custom. The cost is that Compose code is slow until Android compiles it, so each install and update must carry a `.dm` profile with the APK. Compose is not proven on the target TV. The first build step measures it there, and Views stay the alternative if it misses the agreed limits.

**Result of the early check, 2027-01-02.** Compose is below each early check limit on the target TV: start 0.5 s, memory 33 MB, late frames 4.8% and 5.4%. The TV accepts the `.dm` and compiles the app from it. The numbers are in [ticket 27](https://github.com/azimamdan/LilyTV/issues/27).
