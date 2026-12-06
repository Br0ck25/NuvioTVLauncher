# Mobile version (portrait view) (`mobile` branch)

Everything specific to the mobile view lives in this package, `com.nuvio.tv.mobile`. It is one app, not a second one: the TV
screens stay as they are, and in portrait a few screens change at the edges by asking `MobileMode.isMobileView`. On a TV
(and in landscape) every hook below does nothing.

| File here | What it holds |
|---|---|
| `MobileMode.kt` | `MobileMode.isMobileView / isPortrait`, `rememberIsMobileView()` |
| `MobileScaffold.kt` | The bottom bar that replaces the side menu (Apps page left out), Search below the status bar |
| `MobileTuning.kt` | `mobileTap` (finger tap and long press on a card), `mobileHomeRowPadding`, `mobileHomeRowsFraction` |

New phone code goes here. A file outside this package gets one line that calls in.

## Hooks in other files (keep each one line)

| File | Hook |
|---|---|
| `MainActivity.kt` | `if (rememberIsMobileView())` branch that shows `MobileScaffold` instead of the side menu |
| `core/apps/AppsRowVisibility.kt` | `shown` is false on a phone: no Apps row |
| `ui/screens/home/ModernHomeContent.kt` | `mobileHomeRowPadding` (side margin), `mobileHomeRowsFraction` (rows' share of the height) |
| `ui/screens/home/HomeTopBarHeader.kt`, `ModernHomeRows.kt`, `ModernHomeRowsList.kt` | `mobileHomeRowPadding` for the header end margin, row titles, row start, Live TV row start |
| `ui/components/LightweightCard.kt`, `ContentCard.kt`, `GridContentCard.kt` | One `.mobileTap(...)` each: TV cards only took D-pad select |
| `ui/screens/settings/SettingsScreen.kt` | `isHorizonStyle` is also true on a phone: tab rail on top, content below |

## Checking the hooks

`grep -rn "tv.mobile" app/src --include=*.kt` lists every place outside this package that calls in.
