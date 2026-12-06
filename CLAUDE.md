# CLAUDE.md

**Nuvio TV Launcher**: a fork of Nuvio One (Android TV, Compose) with a launcher layer on top. The `mobile` branch makes the same app work well on a **phone: upright, by touch**. There is one UI, not a second app (see "Phone approach"). The owner is not a coder: run every command, test and commit yourself, and explain plainly.

## Hard rules
1. **Merge-friendly first.** Read `LAUNCHER_RULES.md` before touching any file. Our code goes in new files; Nuvio One files get one-line hooks, each listed in `LAUNCHER_TOUCHPOINTS.md`. A hook that grows past about 30 added lines moves out into our own file.
2. **One UI, adapted at the edges.** This is how MyListsTV does it: no `MobileActivity`, no parallel screens. `launcher/LauncherPhone.kt` has `LauncherPhone.isPhone(ctx)`, `isPortrait(ctx)` and `rememberIsPhone()`; a screen asks them and changes one thing (bottom bar instead of side menu, fewer grid columns, smaller margins, no hero, touch gestures). TV behaviour must stay exactly as it is when `isPhone` is false.
3. **Reuse before writing.** The phone-specific code goes in our own files; a Nuvio One file gets a one-line hook (or a short `if (isPhone)` branch) that calls into it, listed in `LAUNCHER_TOUCHPOINTS.md`. If a hook would pass about 30 lines, move the code out.
4. **Touch and vertical.** Touch targets are at least 48dp (the bottom bar's are 56dp). Screens must work upright and sideways. Clicks must work by touch; check long-press and focus-only interactions on a phone and give each a touch way in.
5. **Resources.** Phone strings go in `res/values/strings_launcher.xml`; other resources use the `launcher_` prefix. Manifest entries go in `app/src/launcher/AndroidManifest.xml`, Gradle values in `app/launcher.gradle`.
6. **Keep the APK lean.** No new library when the platform or an existing dependency does the job. No analytics or tracking; no network call that Nuvio One does not already make.
7. **Never commit** secrets, keystores or `local.properties`.
8. **Ask only about product decisions** (what a screen shows, what to cut). Decide technical choices yourself and say what you chose.

## Working rules
1. **Think before coding.** State assumptions. If two readings would change what the user sees, say so or ask.
2. **Simplicity first.** The minimum code that solves the problem. No features that were not asked for, no abstraction for single-use code, no configurability nobody requested.
3. **Surgical changes.** Every changed line traces back to the request. Don't reformat, reorder or "improve" nearby code. Mention unrelated dead code instead of deleting it. Remove only what your own change made unused.
4. **Goal-driven.** Turn each task into a check you can run (a unit test, a build, a screenshot). Never skip or loosen a test to get green. If a check could not be run (for example no Android SDK in the session), say so instead of implying it passed.

## Phone approach and plan (small steps, one commit each)
Same app, same activities. On a phone (not a TV, no Leanback), a screen adapts at the edges:
1. **Navigation:** the side menu becomes a bottom bar (`LauncherPhoneScaffold`, hooked in `MainActivity`). **Done, not yet run on a phone.**
2. **Home:** smaller hero and margins, rows sized for a narrow screen, edge-to-edge insets.
3. **Grids and lists** (Library, Search, Discover, details): column counts and card sizes by width.
4. **Details and stream picker:** taller hero, text sized for a phone, no D-pad-only controls.
5. **Player:** tap to show controls, double-tap to seek, swipe for brightness and volume, landscape on play (MyListsTV's `PlayerTouch.kt` is the model).
6. **Settings:** pages and dialogs usable by touch; no TV-only setup steps.
7. **Dialogs and menus:** touch-sized, reachable without a remote (long-press menus get a tap way in).
Later, if the APK size matters on phones: a separate product flavor.

## Not for phones (skip when `isPhone`, unless the owner asks)
Launcher features: Home button takeover, accessibility service, ADB setup, Button Mapper, Apps row, side-menu app menu, the first-run launcher setup. They stay TV-only.

## Build
- Needs the Android SDK and JDK 17: `./gradlew :app:assembleFullDebug` (check `app/build.gradle.kts` for the exact variant names).
- Run `core/launcher` and `core/apps` unit tests after touching shared code.
- Phone install over Wi-Fi: `adb connect <phone-ip>:<port>` then `adb install -r app/build/outputs/apk/full/debug/*.apk`.

## Git
- Work on branch `mobile` (branched from `1.2.5`). Commit small and often. Don't push other branches or open a PR unless asked.
