# Settings audit: proposal

Nothing in the app has changed. This is what I would change, for you to say yes or no to in `DECISIONS.md`.

The audit was made from the code only: no pictures, no emulator, no TV. How often people use a setting isn't known, so nothing here is based on a guess about that.

## 1. Now and after

| | Now | After |
|---|---|---|
| Settings (each choice counted once per row that shows it) | 736 | 721 |
| Rows you scroll past that hold a setting | 736 | 658 |
| Live TV tabs | 5 | 4 |
| Settings pages | the same | the same |

- 16 rows really go: ten because another row already does the same or nothing uses them, six because choices are joined. One is added (C-30).
- 63 more go behind a row that opens a list with ticks. Nothing is lost there.
- Another 115 rows open a page or are buttons. They aren't counted.
- The app has few useless settings. The real trouble is finding them: about 350 aren't in Settings search.

Nobody loses a feature. Only C-02 (the clock) can really change what someone sees; C-13 has one tiny case.

## 2. The changes, best first

| | Change | What | Why | Who would notice | Risk | Advice |
|---|---|---|---|---|---|---|
| 1 | **C-01** Put every setting in Settings search | Add the missing rows, such as everything on Advanced, nearly all of nuTube, Connected Services, Usenet, TMDB and MDBList. Fix the Sports entry still called "Your Region". | About 350 of the 736 settings can't be found by their name. This helps more than any removal. | Everyone who searches. Nothing moves. | Low | Yes |
| 2 | **C-04** Show the Live TV row's options in one place | Keep the eight rows in Home Content, take the same eight out of Live TV. | They are exact copies of each other. | People who set the row from Live TV. Search still finds it. | Low | Yes |
| 3 | **C-03** Info panel parts: one row with ticks | Nine switches (title, times, category and so on) become "Info Panel Parts", a pop-up with ticks. | They fill most of a screen and belong together. | People who change them: one more press. | Low | Yes |
| 4 | **C-10** Quality rules: one row per subject | Resolutions, qualities, sound and the other subjects each get one row, which opens Preferred, Required and Excluded. Done in both lists. | 46 rows become 16. | People with many rules: one more press. All rules stay. | Low | Yes |
| 5 | **C-05** On Demand choices move to the On Demand page | Move four rows there from Live TV. "On Demand in Streams" and "On Demand Tab Position" become one: **On Demand in the Source List** (Off, First, After First, Last). "Let Auto-Play Pick On Demand" shows only when it can work. | They are about films, not Live TV, and one of them does nothing unless the tab is first. | People who set them: a new place. | Low | Yes |
| 6 | **C-02** One clock setting: 12 or 24-Hour Clock | Automatic, 12-hour or 24-hour, for the whole app. Today Home and Live TV each have their own. | Changing one leaves the other wrong. | People who set the two differently, see the table below. | Medium | Yes |
| 7 | **C-12** One choice: If a Video Won't Start | Show the Error, Try the Other Player, or Try the Next Source. Replaces Auto-switch Engine and Fallback to Next Matching Source. | The two cancel each other, and nothing says so. | Nobody, each old setting keeps its result. | Medium | Yes |
| 8 | **C-08** Remember Last Profile moves to Account & Profiles | Next to the two Return to Profile Picker rows, which then say they are off while it is on. | It switches those two rows off from another page. | People looking for it in Advanced. | Low | Yes, after asking newell00 |
| 9 | **C-09** DNS moves to Advanced | Its text says it covers Live TV, On Demand, movies and sync, and that a VPN uses its own. | It is under Live TV but is used for much more. | People who know its old place. | Low | Yes, after asking newell00 |
| 10 | **C-13** One choice: Channel Names | Hidden, One Line, Two Lines or Detailed. Replaces three switches. | Two of the three do nothing, depending on the others. | Almost nobody, see the table below. | Low | Yes |
| 11 | **C-14** One choice: Pause and Rewind Live TV | Off, When I Pause, or Always. Replaces two switches. | It is one question. | Nobody. | Low | Yes |
| 12 | **C-21** Hide rows while they can't do anything | Mute and Timeout of the Home preview; Play Last Channel in the Preview and OK Opens Full Screen while the preview window is off. | They look like they work, and don't. | Nobody. | Low | Yes |
| 13 | **C-06** Two rows called Channel Order get their own names | "Channel Order in Groups" and "Backup Channel Order". The second stays in both Live TV and Sports. | Two different settings have the same name. | Nobody. | Low | Yes |
| 14 | **C-07** Two rows called Interface Size get their own names | "Home Size" and "Live TV & Sports Size". | Same name, different pages. | Nobody. | Low | Yes |
| 15 | **C-20** One Trailers section in Home Content | The trailer rows of Focused Poster and Detail Page go under one heading. | Eleven rows about trailers are split over two places. | People who know the old place. | Low | Yes |
| 16 | **C-16** Guide details: one row with ticks | Channel numbers, logos, times, episode numbers, the "Now" line, quality badges and the outline of the playing channel. | Seven switches for small details. | People who change them: one more press. | Low | Yes |
| 17 | **C-11** TMDB details: one row with ticks | Eleven switches become "What to Take from TMDB". | They are eleven answers to one question. | People who change them: one more press. | Low | Yes |
| 18 | **C-23** An Expert Video section in Playback | Eight Dolby Vision, HDR10+ and MPV rows, plus Conversion Mode from Advanced, go at the end under their own heading. | They need explaining, and sit between everyday rows. | People who use them: a new place. | Low | Yes, after asking newell00 |
| 19 | **C-15** Clock in Live TV: one row for its look | Position, Size, Opacity and Background open from one row, shown only while the clock is on, as now. | Four rows about one small clock. | People who change them: one more press. | Low | Yes |
| 20 | **C-17** Name cleanup: one row | The three automatic cleanup switches open from one row. | Three rows for one job. | People who change them: one more press. | Low | Yes |
| 21 | **C-18** Webhook: one row for what it sends | Movies, episodes, Live TV, chapters and credits become ticks. | Five switches for one list. | People with a webhook. | Low | Yes |
| 22 | **C-24** Plain names for technical rows | For example "Prefer Binge Group" becomes "Keep the Same Release for the Next Episode", "RGB565 Image Decoding" becomes "Use Less Memory for Pictures", "VOD Disk Cache" becomes "Keep Part of the Video on Storage". The technical word stays in the description. You see all nine names before they are used. | The names say nothing to most people. | People who know the old names; search finds both. | Low | Yes |
| 23 | **C-25** Same names in Essential and Advanced | Four settings have another name in Essential mode. Use the Advanced names in both. | Help from others doesn't match what people see. | Essential users, a little. | Low | Yes |
| 24 | **C-28** Live TV's Integration tab goes away | After C-04 and C-05 only Search Results Order and Preview Channels Behind Search are left. They go to the Guide tab. | A tab for two rows. | People who know the tab. | Low | Yes, if C-04 and C-05 are approved |
| 25 | **C-19** Preload Next Episode Sources moves to Up Next | From Stream Selection. | It is about the next episode. | People who know the old place. | Low | Yes |
| 26 | **C-26** Sports Scores on Home moves to Sports | From Launcher. | It is the only sports row there. | People who know the old place. | Low | Yes |
| 27 | **C-22** Frame rate rows say what they cover | "Frame Rate (Movies & Shows)" and "Frame Rate (Live TV)", and the same for Resolution Matching. | Same names, separate settings. | Nobody. | Low | Yes |
| 28 | **C-29** Live TV frame rate: add "Same as Movies & Shows" | An extra choice in Live TV, used only on new installs. Existing choices stay. | One setting would be simpler, but it can make sense to want it off for Live TV because channels change often. | Nobody. | Low | Your choice |
| 29 | **C-30** Calendar's gear: rename "Opens In" | It becomes "Picking an Episode in Your Guide", as in Settings. "Unwatched Only" also gets a row in Settings. | In Settings, "Opens In" is a different setting. | Nobody. | Low | Yes |
| 30 | **C-31** Say that Buffer Size "None" and the Adaptive Buffer don't go together | A line in the description. | The adaptive one can't work without a buffer. | Nobody. | Low | Yes |
| 31 | **C-27** Remove two switches from the Debug page | Account Tab and Sync Code Features. | Nothing uses them. Only debug builds show them. | Nobody. | Low | Yes |

## 3. What old settings become

### C-02 Clock

The new setting is kept per profile. Home's clock is shared by all profiles today, so each profile starts from it.

| Home's clock | Live TV's 24-Hour Clock | Becomes | Changes anything? |
|---|---|---|---|
| Automatic | never set | Automatic | No |
| Automatic | on | 24-hour | **Yes**, Home, if the device itself uses 12-hour |
| Automatic | off | 12-hour | **Yes**, Home, if the device itself uses 24-hour |
| 12-hour | never set | 12-hour | **Yes**, Live TV, if the device uses 24-hour |
| 12-hour | on | 12-hour | **Yes**, Live TV changes to 12-hour |
| 12-hour | off | 12-hour | No |
| 24-hour | never set | 24-hour | **Yes**, Live TV, if the device uses 12-hour |
| 24-hour | on | 24-hour | No |
| 24-hour | off | 24-hour | **Yes**, Live TV changes to 24-hour |

### C-05 On Demand in the Source List

| On Demand in Streams | Play From On Demand First | Tab Position | Becomes | Changes anything? |
|---|---|---|---|---|
| on | off | First, After First or Last | the same position | No |
| on | on | any | the same position, Play First stays on (and wins) | No |
| off | off | any | Off | No |
| off | on | any | Off, Play First stays on (On Demand is still offered, first) | No |

Let Auto-Play keeps its value in every case. With "Off" the old position is forgotten, so turning it back on starts at Last, the default.

### C-12 If a Video Won't Start

| Auto-switch Engine | Fallback to Next Source | Becomes | Changes anything? |
|---|---|---|---|
| off | on (the default) | Try the Next Source | No |
| off | off | Show the Error | No |
| on | off | Try the Other Player | No |
| on | on | Try the Other Player (it wins today too) | No |

Try the Next Source only works when the app picks the source. With Manual it shows the error, as today, and the row says so.

### C-13 Channel Names

| Show Names | Detailed Rows | Two-Line | Becomes | Changes anything? |
|---|---|---|---|---|
| off | any | any | Hidden | No |
| on | on | off | Detailed | No |
| on | on | on | Detailed | **Hardly**: in channel lists, a long name of a channel without a listing takes one line, not two |
| on | off | on | Two Lines | No |
| on | off | off | One Line | No |

### C-14 Pause and Rewind Live TV

| Pause and Rewind | Rewind Anytime | Becomes | Changes anything? |
|---|---|---|---|
| off | on or off | Off | No |
| on | off | When I Pause | No |
| on | on | Always | No |

C-04 isn't in a table: both places already write the same values. The lists with ticks (C-03, C-10, C-11, C-15 to C-18) keep every stored value as it is.

## 4. The pages after

Pages that aren't named stay as they are.

| Page | After |
|---|---|
| Account & Profiles | Remember Last Profile, Return to Profile Picker (2), Private PIN Keypad |
| Themes & Look | Same pieces. Live TV & Sports is shorter: Info Panel Parts, Channel Names and Guide Details replace 19 rows. Home Size and Live TV & Sports Size |
| Home Content | Home Screen Rows (with the only Live TV Row options), Continue Watching, Focused Poster, **Trailers**, Detail Page |
| Launcher | As now, without Sports Scores on Home |
| Integrations | Same sections. Debrid filters by subject, What to Take from TMDB, What the Webhook Sends |
| Playback | Player (with If a Video Won't Start), Stream Selection, Quality Rules by subject, Up Next (with Preload), the others as now, and **Expert Video** last |
| Live TV | **Setup** (without DNS; one cleanup row), **Guide** (plus the two Search rows), **Playback** (Pause and Rewind as one choice, one row for the clock's look), **Recordings** |
| Sports | As now, plus Sports Scores on Home; Backup Channel Order |
| On Demand | As now, plus On Demand in the Source List, Play From On Demand First, Let Auto-Play Pick On Demand |
| Calendar | As now, plus Unwatched Only |
| Advanced | As now, plus DNS, without Remember Last Profile and Conversion Mode |

## 5. Looked at and left alone

- **The three commercial switches in Recordings.** Joining them looks tidy, but a person can have auto-skip on and detection off, which still works for recordings already checked. Joining would change that.
- **Quality rules for picking a source and for the debrid list.** Same rows, but different values on purpose. C-10 only shortens them.
- **Opening Live TV** (Starting Page, Last Channel in the Preview, Start in Full Screen). They can all be on and each does its own thing.
- **The sidebar's switches, MDBList's ratings, Auto Skip's kinds.** Already lists of ticks.
- **Buffer and network rows in Playback.** Technical, but they work and are already behind a switch.
- **Old stored values without a row.** Kept on purpose, for older versions and backups.
- **Settings that are also in a page's gear panel.** That is handy, not double: both change the same value.
- **Discover, nuTube, Music, VPN, Notifications, Remote & Buttons.** Every row does something of its own, in the right place.

## Before Part B

newell00 is moving settings into Advanced. C-08, C-09 and C-23 touch that page, so they need to hear about it first.
