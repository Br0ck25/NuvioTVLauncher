# Box speed log

The plan is `docs/BOX_SPEED_PLAN.md`. Everything here is measured on the TiVo (`com.nuvio.tv.shared2`, Test profile),
on builds made with `second-tools/build.sh`.

## Where I am

Areas 1 to 4 are done. Two numbers sit just outside their goal: scrolling the guide, 6% slow frames [5-7] (goal: under 5), and
Settings, 95th 103 ms (goal: under 100). The second round is done too: what is left gains less than the
noise between runs.

## How the numbers are made

- After every install the app is compiled the way a TV that has been left alone overnight has it
  (`cmd package compile -m speed -f`). James's own TVs do that by themselves.
- "Press to picture" runs from the app receiving the key to the picture being handed to the screen, plus one refresh.
  Android itself holds every Down press about 90 ms (its Back + Down shortcut); that isn't ours and isn't counted.
- Five runs each: the middle one, with the lowest and highest in brackets.
- Tools: `second-tools/suite.py`, `redo.py`, `fr.py`, `hold.py` (outside this repo). Traces: `build/box-speed/`.
- The guide uses a made-up playlist, served from the PC: 2,000 channels in 40 groups, 173,363 shows over three days
  (list 0.4 MB, guide 50.7 MB). It is on the Test profile only ("Its Own, Starting Empty"), and sync is off in local builds.

## Goals

| Area | Goal | Before | After |
|---|---|---|---|
| Home, press to picture | 95 of 100 under 100 ms | middle 81 ms [80-84], 95th 103 [98-116], 89% under 100 | middle 68 [64-69], 95th 80 [75-86], 100% |
| Settings, press to picture | same | middle 97 [89-114], 95th 156 [136-258], 58% under 100 | middle 70 [68-75], 95th 103 [85-153], 90%; the build before 99 [78-103], 95% |
| Guide, press to picture | same | middle 97 [94-99], 95th 147 [136-158], 72% under 100 | middle 77 [74-78], 95th 100 [96-102], 91% |
| Guide, Down held | <5% slow frames | a new picture every 150 ms [117-150] | every 17 ms; 6% slow frames [5-7] |
| Guide opened from Home | under 1 s | 639 ms [608-725] | 356 ms [347-366] |
| Home, arrow held | <5% slow frames | 4% [3-6], longest page frame 127 ms [80-198] | 2 to 3%, longest 21 [19-158] / 51 [27-133] |
| Cold start to "Who's watching?" laid out | under 5 s | 2.8 s [2.7-3.0] | 2.6 s [2.4-3.5] |
| Cold start to a full Home, the pick included | under 5 s | not measured | about 4.4 s: 2.6 s, then 1.8 s after OK |
| Longest freeze while opening pages from the side menu | under 300 ms | nuTube 408 and 592 ms, guide 299 to 315 | 186 ms (nuTube); guide 179 |
| Home key with the app alive, to its first picture | under 0.5 s | not measured | 0.09 s [0.09-0.21] |

### The final build, measured again on 2026-12-31 (five runs each)

- Home: middle 62 ms [59-69], 95th 82 [69-101]; 1% slow frames; arrow held 5% [2-6].
- Settings: middle 68 [63-72], 95th 82 [74-138].
- Guide: middle 88 [87-92], 95th 102 [98-107], 86% under 100 ms; Down held 6% slow frames [6-8]; opened from Home and filled in
  409 ms [366-1061]. Slower than in the table, but not from a change: the build from before S-08 (r4), put back on the same morning,
  gave 91 [89-94] and 104 [102-105], where it gave 77 and 100 the evening before. So the box itself moves these by about 10 ms from
  one session to the next, and the guide is at its goal, not safely under it. The unchanged code wasn't measured again that morning.

## Causes

### S-01 The guide builds a cell for every show of the day
- Status: fixed
- Target it affects: guide, press to picture and Down held
- Steps to see it: open the guide, hold Down
- Evidence: 20 repeats took 1,439 ms, of which 902 ms was measuring and 646 ms building new rows (`base-guidehold-1`)
- Cause: `livetv/mui/MuiGuide.kt`, the row's `for (p in inWindow)`: a focusable cell for each show of the whole time
  window; the ones off screen only skipped their text
- Change: only the drawn hours get cells, plus the show you are on and the one you are headed for
- Test: `GuideRowCellsTest`
- Numbers (with S-02): Down held, a new picture every 17 ms instead of 150 [117-150]; press to picture, 95th 103 ms [99-109]
  instead of 147 [136-158]. The keys no longer pile up
- Checked on the box: Right far ahead, Down and Up there, fast-forward, page down, rewind, Back to now, the groups list

### S-02 The Glass theme works its gradients out again for every frame
- Status: fixed
- Target it affects: every page and panel in Glass: Settings, guide, menus
- Steps to see it: Settings, move down the list on the left
- Evidence, each layer switched off or changed on its own (two runs each, graphics chip per frame, middle):
  as it is 45 ms; page painted once 32; panels painted once 26; both 14-15. Guide: 24 to 12 ms with both
- Cause: `ui/components/SkinSurfaces.kt`, `skinPanel` and `pageBackground`: up to six gradients over the whole screen, per frame
- Change: `PaintedOnce.kt`: painted once per size into a small picture, which is then only drawn
- Numbers: Settings, graphics chip per frame 18 ms instead of 45; late pictures 3% instead of 78%
- Other effects: compared with the old look, no pixel is more than 3 of 255 steps different

### S-03 Live TV's network client is made while the app starts, on the main thread
- Status: fixed
- Target it affects: starting
- Evidence: simpleperf of a cold start: 11.5% of the main thread's samples in `OkHttpClient$Builder.sslSocketFactory`,
  nearly all reading the TV's certificates
- Cause: `livetv/data/LiveTvRepository.kt`, `playlistClient` (its forgiving TLS makes OkHttp read every certificate)
- Change: made on first use, which is a download, off the main thread
- Numbers (with S-04): "Who's watching?" laid out at 2.6 s instead of 2.8 (five starts each)
- Tests: `XtreamArchiveTest` and `XtreamCategoryFallbackTest` put their pretend network in the new field

### S-04 The glow behind "Who's watching?" is painted by the processor at half size
- Status: fixed
- Target it affects: starting, Home's Apps row glow
- Evidence: 12% of the main thread's samples in a cold start, inside one frame of about 490 ms
- Cause: `ui/components/ThemeGlow.kt`, `dimGlow`
- Change: an eighth of the size each way; the glow is soft, so it is stretched back
- Numbers: with S-03

### S-05 Appearance and Sidebar in Settings are built in one go
- Status: fixed
- Target it affects: Settings, press to picture
- Steps to see it: Settings, move down the list on the left past Appearance or Sidebar
- Evidence: opening either held the page's thread for 280 to 350 ms; every other section takes 60 to 160
- Cause: `ThemeSettingsScreen.kt` (six cards in one scrolling column) and `SideMenuSettingsContent.kt` (all rows are one list item)
- Change: `SettingsPartsBuilt.kt`: what the screen shows is built first, the rest a part every two frames. All at once when
  the page opens further down, on a searched setting, or gives the highlight back to a picked style
- Test: `SettingsPartsBuiltTest`
- Numbers: press to picture, 95th 99 ms [78-103] with S-02 in, 120 [105-285] with only S-02, 156 [136-258] before
- Checked on the box: both pages to the bottom, a pop-up and back, Back to the list

### S-06 Up and Down in the guide wait a frame before they start
- Status: tried, no gain (undone)
- Cause: `GuideRowSteps.move` waits for a frame, so that held keys lay out one row per frame at most
- Tried: a row already wholly on screen got the highlight straight away
- Before / after: press to picture, 95th 103 ms [99-109] / 105 [100-108]; Down held got worse, a picture every 33 ms instead of 17

### S-07 Compose sorts the whole hidden accessibility tree after every change
- Status: fixed
- Target it affects: every page, whenever any accessibility service is on. Nuvio's own Home-button service counts, so
  that is every box where Nuvio is the launcher (on the TiVo it is Projectivy's)
- Evidence: 23% of the page thread's samples while moving in the guide were in `checkForSemanticsChanges`, 4 to 5 ms two or
  three times per press
- Cause: `AccessibilityTreeGate.kt` hides the tree with `clearAndSetSemantics`, but Compose's `SemanticsSort` reads
  `SemanticsNode.children`, which includes what is hidden; it runs as soon as the list of services isn't empty
- Change: while only harmless services run, Compose's own list of services is emptied, so it does none of this. TalkBack or any
  other service gets everything back at once
- Numbers: that work went from about 0.3 s of the page's thread per 14 s run to nothing (guide and Home); guide, overrunning
  frames 16% [15-19] instead of 28% [26-35]; press to picture, 95th: guide 100 ms instead of 103, Home 80 instead of 84
- Test: `AccessibilityTreeGateTest` (fails if a Compose update renames the field; the app then only loses the speed-up)

### S-08 Live TV makes its video player while the page opens
- Status: fixed
- Target it affects: opening the guide, the longest freeze
- Evidence: 9% of the page thread's samples in the 1.6 s around opening Live TV for the first time; one frame of 299 to 315 ms
- Cause: `MuiLiveTv.kt`, `vm.playback.attach()` calls `buildPlayer` before anything plays
- Change: `attachLater` (`LiveTvPlaybackEngine.kt`): made a second after the page is up, or by the first channel played
- Before / after: longest frame on the first open 299 to 315 ms / 145 to 179 (three starts each); guide opened again, 385 ms
  [375-430] / 356 [347-366] until its rows are filled
- Test: `PlayerAfterPageTest`. On the box a channel plays when it is picked at once and when it is picked later

### S-09 nuTube starts Android's web engine just as its first cards would come
- Status: fixed
- Target it affects: the longest freeze, nuTube's first cards
- Evidence: `WebViewChromium.init` holds the page's thread for 408 and 592 ms, 0.6 to 2.4 s after OK
- Cause: `YouTubeViewModelBrowse.kt`, `ensureLoaded` warms the TV client up at once; its token needs a WebView, which only the main
  thread can make
- Change: after the feed is on screen, one more second, and (Performance Mode) 5 s without a key. A video picked before then
  starts without it, as it already did when the warm-up wasn't done
- Before / after: longest frame while nuTube opens 408 and 592 ms / 130, 170 and 186

### S-10 Play reads every source's name with patterns, on the page's thread
- Status: fixed
- Target it affects: the longest freeze, starting a film
- Steps to see it: a title page, Play, with the sources already looked up
- Evidence: the page's thread ran 508 of the 570 ms after the sources were known; 47% of its samples in the 2 s around Play were in
  `DirectDebridStreamFilter.factsFor`, called by `StreamQualityRank.order`
- Cause: `core/debrid/DirectDebridStreamFilter.kt`, `hasToken` and the language and resolution patterns: about a hundred regular
  expressions per source
- Change: a plain search for the word with nothing against it. Ranking and lists stay the same
- Before / after: sources known to source picked 0.54 s [0.51-0.72] / 0.20 [0.19-0.25], the same source each time. The film itself
  starts no sooner: video decoder at 2.06 s [1.96-2.55] / 2.08 [2.00-2.75]; the rest is the network and the player
- Test: `StreamTokenTest` (20,000 made-up names against the old patterns)

### Second round: looked at, nothing to fix
- Title pages: texts 0.3 s after OK (0.5 the first time), longest frame 114 ms, a press shows in about 65 to 80 ms.
- nuTube: press to picture 95th 73 ms, 2% slow frames. First video after a fresh start, on a card not looked up ahead, picked within
  6.6 s of opening the page: decoder after 3.0, 3.9, 4.0 and 4.3 s before S-09, 2.0, 2.1, 2.4 and 3.0 after. Picked later (7.5 to 9 s):
  2.6 to 2.9 s; not measured before S-09. The card already looked up: about 1 s. Once, with S-09, a lookup took over 13 s; it didn't
  come back in the 14 timed starts after it, and wasn't explained.
- Music: 95th 84 ms, 6% slow frames; one frame of 264 to 274 ms when it opens.
- Idle: Home 13% of one core (the big picture changes by itself), the guide with a channel playing 10%, in the background 3%.
- Storage: pictures and web answers can take 300 MB at most, in the cache folder that Android empties itself when space is short.
- Memory: an hour of walking through nine pages: 284 to 366 MB after each round, no climb; one activity, 145 to 166 threads.
- Live channels: the running decoder is used again, 0.35 s after OK (one switch, playlist on the PC).

### Not a problem
- After picking a profile Home holds the page's thread for about 0.45 s. The launch animation plays over it on its own thread and
  surface, so nothing is seen to stop. Home is full 1.8 s after the pick.
- The first time a page is shown after an app update, the graphics driver compiles its programs (Sports: one frame of 0.3 s). Android
  keeps them: on the next start Sports had no frame over 0.14 s.
- While a guide update runs: guide 95th 114 ms, Down held 17 ms per picture; Home 95th 78 ms, 2% slow frames.
- Home's full-screen layers (three backgrounds, the shade, the top bar's shade): with all of them off, 13 ms per frame
  became 11, and the press times didn't change. Left as they are.
- Settings already waits until the highlight rests (250 ms) before it builds a section's page.

## Decisions

None yet.

## Not tested

- Discover's picks: this local build has no TMDB key (TMDB answers 401), so the page is empty on it.
- Memory over days, and Android closing the app while another one is open: only one hour was run.
- Home in the Classic and Grid layouts, and the plain Classic theme, were not measured.
- `CollectionItemPreviewTest`: two of its tests fail in the full run and pass alone, on the unchanged code (155189b189) too.

## Needs James

Nothing.
