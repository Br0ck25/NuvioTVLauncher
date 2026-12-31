# Speed on small boxes: measure, fix and protect

A job for an AI coding agent with a **TiVo Stream 4K** on adb: make the app as quick and easy to use on it as possible, without losing a feature.
The prompt to start it is at the end. Delete this file when the job is finished and the owner agrees.

## 1. Goal and limits

Every press answers at once, pages open quickly, nothing stutters, and the app stays that way after days of running.

**Done means all of these:**

1. Every row of the targets table (section 4) has a number from the TiVo before and after. It is met, or `REPORT.md` says why not and what it would take.
2. Every change kept has before and after numbers from the same device, build type and data, and a commit of its own.
3. Every line of `FEATURES.md` passes after the changes as it did before.
4. The full unit suite and all script checks pass, with no test loosened and no baseline raised.
5. The new measuring runs are in the repo and can be repeated by anyone with a box.
6. The report says plainly what was not measured or not tested.

**Not part of the job:** new features, redesigns, tidying Settings (`docs/SETTINGS_AUDIT_PLAN.md`), rewrites of code that isn't slow, library upgrades unless one is the proven fix.

**Keeping every feature** means:

- Nothing is removed, hidden, or made to need more presses.
- An effect may be lighter or off while Performance Mode is on, as today. If it has a switch, turning that switch on must still make it work (`PerformanceMode.kept`).
- Settings, their defaults and what they sync stay as they are. Picture and sound quality of playback is never lowered to save work.
- Something may load later, but never arrive missing, stale without saying so, or only after a second try.

**Already decided, so don't ask:** fixes that meet the rules above; small commits on the work branch; adding measuring code that costs nothing when it isn't used.

**Owner decisions, so don't do them:** a new setting, a changed default, a new effect that Performance Mode turns off, smaller playback buffers, anything a person
would see on a box that isn't slow. Write them in `DECISIONS.md` with numbers, options and a recommendation, then go on with other work.

## 2. Facts about this project

Checked on `1.3.0-brock` at `cc1aefa9`. If the code disagrees, trust the code and correct this section. `tv/` is `app/src/main/java/com/nuvio/tv/`.

**Read first:** `CLAUDE.md`, `docs/INDEX.md`, `docs/PERFORMANCE.md`, `baselineprofile/README.md`, sections 3 to 6 of `docs/LAUNCHER_RULES.md`, and the `CLAUDE.md` of a package before changing it.

### The box

Published specs, to be confirmed in phase 0: Amlogic S905Y2 (four Cortex-A53 cores at 1.8 GHz), Mali-G31 MP2, 2 GB of RAM, 8 GB of storage, probably 32-bit Android.
Sources disagree on the Android version (9 to 12), and several steps below depend on it.

### What is there already: don't build it again

| What | Where |
|---|---|
| Performance Mode: automatic on boxes with 2 GB or less, or when Home keeps stuttering | `tv/core/performance/PerformanceMode.kt`; what it changes: `docs/PERFORMANCE.md` |
| Memory sizes for buffers, pictures and the guide | `tv/ui/screens/settings/MemoryBudget.kt` |
| Background jobs one at a time; work that waits for movies and the remote | `tv/core/runtime/BackgroundJobs.kt`, `tv/livetv/data/BackgroundWork.kt` |
| Pictures decoded one at a time while scrolling | `tv/core/image/ScrollAwareDecodeLock.kt` |
| Letting go of memory, and a fresh start in standby | `tv/livetv/data/MemoryPressure.kt`, `tv/core/launcher/StandbyRestart.kt` |
| Code compiled at install, and fully at standby after setup or an update | the profiles in `app/src/main/`, `tv/core/launcher/LauncherIdleCompile.kt` |
| Held arrow keys slowed down | `tv/ui/util/DpadThrottleModifier.kt`, `DpadFastScrollModifier.kt` |

### What can already measure

| What | How |
|---|---|
| Frames and cold start in six journeys: Home scroll, fast scroll, title pages, player, Settings and Library, Sports | `scripts/perf_baseline.sh metrics` |
| Share of slow frames per page | the Start-Up Report's "Smoothness" lines (`tv/livetv/model/LiveSmoothness.kt`), after 300 frames on a page |
| Milliseconds from process start to the main points of starting up | `files/startup-timing.txt` in the app's external folder (`tv/core/launcher/StartupTiming.kt`) |
| Channel change to first picture | logcat tag `NuvioLiveTune`, `first-frame ms=` (`tv/livetv/player/FastTuneReport.kt`) |
| How long guide and Sports updates took | the Start-Up Report (`LiveTvLoadReport`) |
| Disk and network use on the main thread | logcat tag `StrictMode`, only in builds with `IS_DEBUG_BUILD` (debug and benchmark) |

### Traps

- **A benchmark run can wipe the app.** With Benchmark 1.4.1, below Android 14 and without root, `CompilationMode.None` and `Partial` uninstall and reinstall the app under test: sign-in,
  playlists and settings are gone. For runs with real data, compile once by hand and use `CompilationMode.Ignore()`.
- **`frameOverrunMs` needs Android 12.** Below that, compare `frameDurationCpuMs` and `dumpsys gfxinfo`.
- **Making a baseline profile needs Android 13 or root.** Measure on the TiVo, generate on an emulator.
- **The benchmark is its own app** (its ID ends in `.debug`), with its own data. Check with `adb shell pm list packages com.nuvio`.
- **The journeys look for English labels** and can't switch the language on older Android. Set the TiVo to English.
- **Debug builds are far slower.** Never report their speed. They are fine for finding a cause.
- **Performance Mode is on by itself here,** so what it already turns off isn't the cause of a stutter.
- **An app just installed or updated is slow** until it is compiled. Always record the compile state with a number.
- **Heat and other apps move the numbers.** Same room, same state, five runs, the middle value and the spread.

## 3. Leads

Read from the code, never measured. Prove each on the box before changing anything.

| # | Lead | Where | How to check |
|---|---|---|---|
| S-01 | "Small box" has two meanings. `PerformanceMode.smallBox` is real RAM; `MemoryBudget.isLowRamTier` is only whether Android allows the app under 512 MB. A 2 GB box that allows 512 MB is small for one and big for the other, so about 30 places take the big-box path: no guide window in memory, 16 picture downloads at once instead of 6, no pacing of guide updates, no limit on add-ons asked at once | `MemoryBudget.kt`; every use of `isLowRamTier` | `getprop dalvik.vm.heapsize`; logcat tag `MemoryBudget`. Under 512 MB: close this lead for the TiVo |
| S-02 | Start-up work on the main thread before the first frame | `NuvioApplication.onCreate`; `startActivityServices` in `MainActivity.kt` | `startup-timing.txt`, a trace, `StrictMode` lines |
| S-03 | The Home key from another app: a process that was closed starts cold | `tv/core/launcher/LauncherHost.kt`, `LauncherAccessibilityService.kt` | time it with the app alive and with it closed by Android |
| S-04 | The guide redraws or reads too much per key press, most of all when an arrow is held | `tv/livetv/ui/LiveTvGuideScreen.kt`, `tv/livetv/mui/MuiGuide.kt`, `MuiLiveTv.kt` | a trace of a held arrow; count recompositions |
| S-05 | Pages whose own code never asks Performance Mode: title pages, and the backgrounds coloured from the artwork (Home and title pages, off by default) | `tv/ui/screens/detail/`, `tv/ui/components/artwork/` | frames with each Background Mode |
| S-06 | nuTube and Music have few lighter paths (nuTube's previews; Music's picture size and lyrics) and no journey | `tv/youtube/`, `music-tv/kotlin/com/nuvio/tv/music/` | the new journeys |
| S-07 | Memory grows over days, or Android closes the app while another one is open | `dumpsys meminfo` every hour | the 24-hour run |
| S-08 | Storage: pictures keep up to 200 MB and web answers 2 x 50 MB, whatever is free, next to the guide's database | `NuvioApplication.newImageLoader`, `tv/core/di/NetworkModule.kt`, `EpgDatabase.kt` | folder sizes after a week; behaviour with under 300 MB free |
| S-09 | Updates (guide, Sports, sync) land while someone is browsing | `BackgroundWork.kt`, `BackgroundJobs.kt`, `LiveTvRepositoryRefresh.kt` | frames on Home during a guide update, compared with none |
| S-10 | Timers and loops that run with nothing to do | `delay(` loops outside `BackgroundWork.awaitIdle()` | `top -H` with Home still for five minutes |

**About S-01.** `MemoryBudgetTierTest` says on purpose that 2 GB of RAM with 512 MB allowed keeps the big playback budget (435 MB). So split the two questions: pages, guide, pictures and
background work ask one shared "is this box small" answer (either test says so), while playback buffers stay with `MemoryBudget`. If the numbers show that budget is too big for
2 GB, that is an owner decision. Go through the uses one by one: a few are about playback or the player's choice of source, and those stay.

## 4. Targets

Starting goals, to be corrected once after the baseline and then left alone. "Press" means the key reaches Android.

| # | What | Goal on the TiVo |
|---|---|---|
| T-01 | Press to highlight moved, on Home, the guide and Settings | under 100 ms, 95 of 100 presses |
| T-02 | Slow frames while scrolling: Home, guide, Sports, title page, nuTube, Music | under 5% |
| T-03 | Longest freeze while browsing | under 300 ms |
| T-04 | Home key to a Home that takes presses, app still alive | under 0.5 s |
| T-05 | Cold start to a Home that takes presses | under 5 s |
| T-06 | Guide opened, with rows filled | under 1 s |
| T-07 | Channel change to picture, on a fixed test channel | under 2.5 s |
| T-08 | Title page opened, with its buttons ready | under 1 s |
| T-09 | OK on a source to picture, on a fixed file | under 4 s |
| T-10 | Processor use with Home still for five minutes | under 3% of all cores |
| T-11 | Memory after 24 hours, against 30 minutes after start | under 15% more |
| T-12 | Crashes, freezes reported by Android, closed while in front, in 24 hours | 0 |
| T-13 | Dropped frames in ten minutes of 4K HDR and of 1080p60 live TV | under 0.1% |

T-07 and T-09 depend on the provider and network. Use the same local or stable stream each time, and report app time apart from network time where the log allows it.

## 5. Working files

Keep them current, so a new session can carry on:

- `docs/box-speed/PROGRESS.md`: phase, last thing finished, next step, facts about the box, commands that work, anything blocked.
- `docs/box-speed/RESULTS.md`: the targets table with one column per measured build: commit, build type, compile state, date, middle value and spread.
- `docs/box-speed/FINDINGS.md`: one entry per cause, in the form below.
- `docs/box-speed/FEATURES.md`: the feature list, with a result before and after.
- `docs/box-speed/DECISIONS.md`: questions for the owner.
- `build/box-speed/`: traces, logs and pictures. Never commit them: they can show account details, playlist addresses and what was watched.

```
### S-01 Short title
- Status: open | fixed (commit) | tried, no gain (undone) | owner decision | not a problem (why)
- Target it affects:
- Steps to see it:
- Evidence: number, and the trace slice or stack that shows the cause
- Cause: file:line
- Change:
- Before / after (middle of 5, spread):
- Other effects: features, other pages, a faster box:
- Test:
```

## 6. The phases

In order. Commit and update `PROGRESS.md` at the end of each, then go straight on.

### Phase 0: Set up

1. Make the branch `box-speed` from the newest version branch (`1.3.0-brock` when this was written); if it exists, carry on from it. `git submodule update --init --recursive`.
2. Run the script checks and the full unit suite, and record what fails already.
3. Find the TiVo in `adb devices` and use `adb -s <serial>` in **every** command. Check `ro.product.model` before the first install. Touch no other device without the owner's yes.
4. Record the facts about the box in `PROGRESS.md`:
   ```
   adb -s S shell getprop ro.product.model
   adb -s S shell getprop ro.build.version.sdk
   adb -s S shell getprop ro.product.cpu.abilist
   adb -s S shell getprop dalvik.vm.heapsize
   adb -s S shell getprop dalvik.vm.heapgrowthlimit
   adb -s S shell cat /proc/meminfo
   adb -s S shell df -h /data
   adb -s S shell wm size
   adb -s S shell dumpsys display
   ```
5. Build a release-type test app, which installs next to the real one. Use the owner's usual keystore and app keys; if they are missing, ask, and never write them down or commit them.
   ```
   ./gradlew :app:assembleFullRelease -q -PlivetvTestBuild=true
   ```
   Its ID is `com.nuvio.tv.launcher.test`. For quick debug builds that only look for a cause: `./gradlew :app:assembleFullDebug -q -PdevAbi=<abi>`, with `armeabi-v7a` if
   the list in step 4 has no `arm64-v8a`, and `-PlivetvDebugAppId=com.nuvio.tv.launcher.speed` so it never replaces the real app.
6. Ask the owner to set the test app up on the TiVo, on the Nuvio profile **Test**, never a family profile: a large playlist with its guide, their usual add-ons, a full Home, Sports,
   nuTube and Music. Record the sizes (channels, guide entries, rows), not names or addresses. Never ask for a password in chat.
7. Fix a test set: one title, one episode, one file for playback, two channels, one nuTube video, one playlist of songs.

**Finished when** the test app runs on the TiVo with real data and the facts are written down.

### Phase 1: Be able to measure

1. Add the missing journeys to `baselineprofile/`: **guide** (open, 20 rows down, held arrow, sideways, groups), **channel change** (10 in a row), **nuTube** (Home rows, a video, Back),
   **Music** (Library, a playlist, the player), and **Home key** (another app in front, then Home). Follow `sportsJourney()`: say what wasn't reached instead of failing silently.
2. Add a run on real data: `CompilationMode.Ignore()`, no reinstall, no cleared data. Add it to `scripts/perf_baseline.sh` as its own command.
3. Make the start-up benchmark also report when Home is ready, not only its first frame, from the app's own "fully drawn" report.
4. Write `scripts/box_speed.sh <serial> <package>` for what the benchmark can't do: `gfxinfo` per page, memory, processor use when still, folder sizes, and the times from
   `startup-timing.txt` and `NuvioLiveTune`. Useful commands:
   ```
   adb -s S shell dumpsys gfxinfo PKG reset          # then do the steps, then:
   adb -s S shell dumpsys gfxinfo PKG
   adb -s S shell am start -W -n PKG/com.nuvio.tv.MainActivity
   adb -s S shell dumpsys meminfo PKG
   adb -s S shell top -b -n 1 -H -m 20
   adb -s S shell dumpsys package dexopt             # compile state
   adb -s S logcat -s NuvioLiveTune StartupTiming MemoryBudget StrictMode
   adb -s S shell cat /sdcard/Android/data/PKG/files/startup-timing.txt
   ```
5. If a number can't be read from outside (T-01, T-06, T-08), add a named trace section in the app at that point. Keep it to a few.

**Finished when** two runs of the same build agree within 10%. If they don't, fix the measuring first: nothing smaller than the noise can be proved.

### Phase 2: Baseline

1. Measure every target, five runs each, in two states: just installed, and fully compiled (`scripts/adb-speed-compile.sh PKG`). People live with both.
2. Repeat T-01 to T-06 while a guide update runs.
3. Do the 24-hour run: used for an hour, then left, with other apps opened now and then.
4. Take a system trace of each of the five worst cases, with Perfetto (or Android Studio's profiler).
5. Write `FEATURES.md` from `guide/*.md`, `docs/release_test_cases.csv` and `docs/UI_RELEASE_CHECK.md`: one line per feature a person can use on a TV. Go through it once on the TiVo. What is
   broken already is written down, not blamed on later work.
6. Correct the targets once, with a reason for each change.

**Finished when** `RESULTS.md` has a full first column and every worst case has a trace.

### Phase 3: Find causes and put them in order

1. For each missed target, name the cause from its trace: main-thread work, recomposition, layout, drawing on the GPU, garbage collection, waiting for a lock, disk or network. "The page is heavy"
   is not a cause.
2. Go through the leads in section 3: proved, or closed with the number that closes it.
3. Order by: how often people meet it, times how much time it costs, against how risky the fix is. The remote and Home come before rare pages.

**Finished when** each open finding has a cause with a file and line.

### Phase 4: Fix, one cause at a time

For each finding, highest first:

1. Write what you expect to gain, and on which target.
2. Make the smallest change that removes the cause. Prefer, in this order: don't do the work; do it once and remember it; do it later; do it off the main thread; do it cheaper; and only then
   show less while Performance Mode is on.
3. Write a unit test when the fix is logic (which box counts as small, what waits for what, how often something runs).
4. Build, measure the target it affects, and the two nearest to it.
5. **Keep it only if the gain is larger than the noise and nothing else got worse.** Otherwise undo it completely and write down that it didn't help.
6. Check its features in `FEATURES.md`, highlighted item and Back included. Commit with the numbers in the message.

The likely order, unless the baseline says otherwise:

| Step | Work | Leads | Targets |
|---|---|---|---|
| A | One answer to "is this box small" | S-01 | T-02, T-11, T-12 |
| B | The remote: held arrows and highlights on Home, then the guide | S-04 | T-01, T-02, T-03 |
| C | Start and Home key | S-02, S-03 | T-04, T-05 |
| D | Guide opening, channel changes, updates while browsing | S-04, S-09 | T-06, T-07 |
| E | Title pages, artwork backgrounds, nuTube, Music | S-05, S-06 | T-02, T-08 |
| F | Memory, storage, idle work | S-07, S-08, S-10 | T-10, T-11, T-12 |
| G | Playback: start, seek, 4K HDR, passthrough sound, frame-rate matching | the baseline | T-09, T-13 |
| H | Compile lists: add the new journeys, then generate on an emulator | all | T-02, T-05 just after install |

After each step, run the unit tests of the packages you touched, and measure all targets again.

### Phase 5: Ease of use

Speed that is felt, not only measured. On the TiVo with its own remote, or `adb shell input keyevent` where nobody can hold it:

1. Do these ten tasks, counting presses and waits: open the last show, find a film by name, play it, change the source, turn on subtitles, open the guide, change to a channel far down the
   list, record a programme, play a nuTube video, go Home from each.
2. Fix what breaks the rules already in `docs/THEME.md`, and these: something visible changes on every press at once; a page shows its frame straight away and fills in; content that arrives
   late never moves the highlight; Back returns to the same item; the highlight is never lost, also after standby and after the Home key.
3. Setting up on a fresh TiVo: the Home button, taking over from TiVo's launcher, and coming back after a restart.
4. A layout change or fewer steps through a different design goes in `DECISIONS.md`.

### Phase 6: Protect

1. Go through all of `FEATURES.md` again. Anything worse than before is fixed or its cause undone.
2. Measure on a faster box or a TV emulator too: nothing may be slower or look different there. If there is none, say so in the report.
3. Repeat the 24-hour run on the final build, then ask the owner to use it for a week.
4. Update `docs/PERFORMANCE.md` (what changed, how to measure, the TiVo's numbers), the "Never measured" line in `docs/LAUNCHER_RULES.md`, `docs/INDEX.md` and `docs/CHANGELOG.md`.
   Run `scripts/gen_map.py`.
5. Run the script checks, the full unit suite and a clean build. Then start "UI checks" once by hand on the final commit.
6. Write `docs/box-speed/REPORT.md`: before and after for every target, what changed, what was tried and undone, owner decisions, what is blocked, what wasn't tested.

## 7. Working rules

- Never give a number you didn't measure, or call something faster without before and after. Say which build and compile state it came from.
- One cause per commit. No drive-by clean-up, renames or upgrades.
- Never skip, delete or loosen a test, raise a baseline, or remove a feature to reach a target. If a test describes behaviour you mean to change, say so in the commit and the report.
- On the TiVo: install and remove only the test, speed and benchmark apps. Never clear or uninstall the owner's real app, reset the box, or change system settings without writing down the old
  value and putting it back. If the test app must become the Home app for a step, put the old one back after.
- Don't open a pull request, merge, tag, release or run the release workflows. Push only `box-speed`, never force-push, and group commits into few pushes.
- Don't change version numbers, signing, accounts, sync data or the server.
- If there are uncommitted changes that aren't yours at the start, ask first.
- If something is blocked (box offline, a sign-in needed), write it down and do the next thing that isn't.

## 8. The prompt

Start the agent in the repository folder, on the computer that reaches the TiVo with `adb`, and paste this:

```
Carry out docs/BOX_SPEED_PLAN.md from start to finish. Read it, then CLAUDE.md and the files it tells you to read, before doing anything else.

You have this project and a TiVo Stream 4K on adb. Your job is to make the app as quick and easy to use on that box as you can while keeping every feature. Work from measurements on the box: find what is slow, prove the cause, fix it, and show with before and after numbers that it helped.

If docs/box-speed/PROGRESS.md exists, continue from where it stops. Otherwise start at phase 0.

- Work through the phases in order without stopping for approval between them. Measure before you change app code.
- The leads in section 3 come from reading the code and were never measured. Prove or close each one. Expect some to be wrong.
- Keep a change only if it helps by more than the noise and nothing else gets worse. Undo the rest and write down that it didn't help. That is a useful result.
- Keep every feature, setting and default, and the quality of playback. A lighter version is only for Performance Mode, and the user's own switch must still win.
- Matters in section 1's owner list go in DECISIONS.md with numbers and a recommendation. Then carry on with other work.
- Use only the TiVo and emulators. Use the test app ID, never replace, clear or uninstall my real app, and put back any system setting you change.
- Take care with the benchmark: on this box it can uninstall the app it tests. Section 2 says how to avoid that.
- You may create the box-speed branch, commit to it and push it. Don't push any other branch, open a pull request, merge, tag or release.
- Keep passwords, playlist addresses and account details out of commits, logs you save in docs, and chat.
- Keep PROGRESS.md, RESULTS.md and FINDINGS.md up to date, so another session can take over at any point.
- Don't call anything faster, fixed or passing unless you saw it. Don't loosen tests or raise baselines to get green.

Ask me only for things you can't do yourself, such as signing in on the box, and ask for them together.

Stop when section 1's "Done means" list is met, or when everything left is blocked or needs me. Then give me a short summary: the targets before and after, the changes that mattered most, what you tried that didn't help, what needs my decision, and what you couldn't test.
```

If it stops early or a new session is needed:

```
Continue docs/BOX_SPEED_PLAN.md from docs/box-speed/PROGRESS.md. The same rules apply. Check git status, the last few commits and that the TiVo answers on adb first, then do the next unfinished step.
```

Without the TiVo at hand, this part can be done on its own:

```
Carry out only phase 1 of docs/BOX_SPEED_PLAN.md, steps 1 to 5, on the box-speed branch. Read the plan and CLAUDE.md first. There is no TiVo connected: write the journeys and scripts, build them, try them on a TV emulator if there is one, and change no app behaviour. Write in docs/box-speed/PROGRESS.md what still has to be tried on the box. Then tell me what you tested and what you didn't.
```
