# CLAUDE.md

**Nuvio TV Launcher**: a fork of Nuvio One (Android TV, Compose) with a launcher layer on top. The `mobile` branch adds a **vertical, touch-first phone UI** that shares the fork's data layer. The owner is not a coder: run every command, test and commit yourself, and explain plainly.

## Hard rules
1. **Merge-friendly first.** Read `LAUNCHER_RULES.md` before touching any file. Our code goes in new files; Nuvio One files get one-line hooks, each listed in `LAUNCHER_TOUCHPOINTS.md`. A hook that grows past about 30 added lines moves out into our own file.
2. **Mobile code lives in `com.nuvio.tv.mobile` (`app/src/main/java/com/nuvio/tv/mobile/`).** The TV UI is not edited for mobile. Share logic by calling the existing repositories, ViewModels and `domain/` models, never by copying them.
3. **Reuse before writing.** Before a new class, search `domain/repository`, `data/`, `core/` and the existing ViewModels. If a TV ViewModel is tied to focus or D-pad state, write a small mobile ViewModel over the same repositories rather than adding fields to the TV one.
4. **Touch and vertical.** Portrait is the default. Touch targets are at least 48dp. No D-pad or focus-ring assumptions. Plain Material 3 (`androidx.compose.material3`) in the mobile package; the TV Material library (`androidx.tv`) is for TV screens only. Use `NuvioTheme` so colours and fonts match the TV app.
5. **Resources.** Mobile strings go in `res/values/strings_mobile.xml` (never `strings.xml`). Other resources use a `mobile_` prefix. Manifest entries go in `app/src/launcher/AndroidManifest.xml`, Gradle values in `app/launcher.gradle`.
6. **Keep the APK lean.** No new library when the platform or an existing dependency does the job. No analytics or tracking; no network call that Nuvio One does not already make.
7. **Never commit** secrets, keystores or `local.properties`.
8. **Ask only about product decisions** (what a screen shows, what to cut). Decide technical choices yourself and say what you chose.

## Working rules
1. **Think before coding.** State assumptions. If two readings would change what the user sees, say so or ask.
2. **Simplicity first.** The minimum code that solves the problem. No features that were not asked for, no abstraction for single-use code, no configurability nobody requested.
3. **Surgical changes.** Every changed line traces back to the request. Don't reformat, reorder or "improve" nearby code. Mention unrelated dead code instead of deleting it. Remove only what your own change made unused.
4. **Goal-driven.** Turn each task into a check you can run (a unit test, a build, a screenshot). Never skip or loosen a test to get green. If a check could not be run (for example no Android SDK in the session), say so instead of implying it passed.

## Mobile plan (small steps, one commit each)
1. Shell: `MobileActivity`, portrait lock, bottom navigation (Home, Search, Library, Settings). **Done as a scaffold; screens are placeholders.**
2. Home: vertical list of catalog rows (poster cards, swipe sideways) from `CatalogRepository`.
3. Details and stream picker, tap to play.
4. Player: portrait/landscape, tap controls, pinch/double-tap seek, rotate-to-fullscreen.
5. Search, Library, Continue Watching.
6. Settings: addons, account sign-in (QR/phone sign-in is not needed on a phone), playback.
7. Decide how phones get the build: separate product flavor or same APK. Today the mobile entry is a second launcher icon in the same APK, labelled "Nuvio Mobile (preview)".

## Not for mobile (cut unless the owner asks)
Launcher features: Home button takeover, accessibility service, ADB setup, Button Mapper, Apps row, side-menu app menu. They stay TV-only.

## Build
- Needs the Android SDK and JDK 17: `./gradlew :app:assembleFullDebug` (check `app/build.gradle.kts` for the exact variant names).
- Run `core/launcher` and `core/apps` unit tests after touching shared code.
- Phone install over Wi-Fi: `adb connect <phone-ip>:<port>` then `adb install -r app/build/outputs/apk/full/debug/*.apk`.

## Git
- Work on branch `mobile` (branched from `1.2.5`). Commit small and often. Don't push other branches or open a PR unless asked.
