# Settings audit: inventory

Every row on every Settings page, in page order, read from the code on the `settings-audit` branch (not from pictures).

**736 settings** (rows that keep a choice), plus 115 rows that open a page or only do something.

How to read it:

- **Stored as** is the owner and the stored name in `SharingCatalog.kt`; names without an owner have a store of their own.
- **Shown when** is the condition in the code around the row. Empty: always, or a condition too long to show here.
- **Read by** names the files that act on it, leaving out Settings, storage and sync. Empty: the value goes through a store of its own or a helper, so the script that made this list could not name the file.
- **Verdict** points to a change in `PROPOSAL.md` (C-01 and so on). "Keep" means no change is proposed.
- Choices are the stored values, not the words on screen.

| Page | Settings |
|---|---|
| Account & Profiles | 3 |
| Themes & Look | 140 |
| Home Content | 46 |
| Notifications (phones) | 4 |
| Sidebar | 18 |
| Launcher | 14 |
| Content & Addons | 3 |
| Integrations | 130 |
| Playback | 147 |
| Playback (Essential) | 8 |
| Discover | 14 |
| Live TV | 101 |
| Sports | 28 |
| nuTube | 26 |
| Music | 11 |
| On Demand | 7 |
| Calendar | 9 |
| Remote & Buttons | 2 |
| VPN | 4 |
| Advanced | 12 |
| About | 5 |
| Debug (debug builds) | 4 |

## Account & Profiles

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| AP-001 | Profiles | Return to Profile Picker on Standby | Switch | `launcher_profile_idle` | On, Off |  | device | yes |  |  |  | Keep |
| AP-002 | Profiles | Return to Profile Picker After | Choice | `launcher_profile_idle` |  |  | device | yes |  |  |  | Keep |
| AP-003 | Profiles | Private PIN Keypad | Switch | `this device` | On, Off |  | device | no, this device |  |  |  | Keep |

## Watch Party

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| WP-001 |  | … of … seats | Button |  |  |  |  |  | `party != null` |  |  | Keep |
| WP-002 |  | Join a Watch Party | Button |  |  |  |  |  |  |  |  | Keep |

## Themes & Look

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TL-001 | Theme | Main Theme | Choice | `profile:theme_settings/selected_theme` |  |  | profile | yes |  |  |  | Keep |
| TL-002 | Theme | Accent Color | Choice | `profile:theme_settings/custom_theme_colors` |  |  | profile | yes |  |  |  | Keep |
| TL-003 | Theme | Add or Make a Theme | Button |  |  |  |  |  |  |  |  | Keep |
| TL-004 | Theme | Use One Theme Everywhere | Opens a page |  |  |  |  |  | `ownSkins.isNotEmpty()) SettingsGroupCard(modifier = Modifier.fillMaxWidth()` |  |  | Keep |
| TL-005 | Theme and phone | AMOLED Black | Choice | `profile:theme_settings/amoled_mode` |  | LookChoice() | profile | yes |  |  |  | Keep |
| TL-006 | Theme and phone | Same as TV | Switch | `profile:theme_settings/phone_theme_own` | On, Off | On | profile | yes |  |  | StalkerClient, StalkerWire, Models +300 | Keep |
| TL-007 | Menu Bar (phone) | Navigation Bar | Choice | `phone look store` |  |  | profile | yes |  |  |  | Keep |
| TL-008 | Each part | Theme | Choice | `profile:theme_settings/launcher_skin` |  |  | profile | yes |  |  |  | Keep |
| TL-009 | Sidebar | Hide Sidebar | Switch | `profile:layout_settings/sidebar_collapsed_by_default` | On, Off | Off | profile | yes | `!touch` |  | MainActivity | Keep |
| TL-010 | Sidebar | Show Logo | Switch | `launcher_menu_logo` | On, Off |  | device | no | `!touch` |  |  | Keep |
| TL-011 | Sidebar | Divider Lines | Switch | `live/side_menu_line` | On, Off | On | profile | yes |  |  | MainActivity, HomeMusicRowChoices, HomeRowDialogs +24 | Keep |
| TL-012 | Settings | Settings Theme | Choice | `profile:theme_settings/settings_skin` |  |  | profile | yes |  |  |  | Keep |
| TL-013 | Text & Size | App Font | Choice | `profile:theme_settings/selected_font` |  |  | profile | yes |  |  |  | Keep |
| TL-014 | App Icon & Banner | App Icon & Banner | Choice | `shared:livetv_app_icon/launcher_follows_icon_color` |  | On | device | yes |  |  | AppIconManager, AppIconSplash | Keep |
| TL-015 | Quick Settings | Arrange Your Info Bar | Opens a page |  |  |  |  |  |  |  |  | Keep |
| TL-016 | Quick Settings | Show Info in Ambient Mode | Choice | `launcher_clock / launcher_weather` |  |  | device | yes |  |  |  | Keep |
| TL-017 | Quick Settings | Clock | Choice | `launcher_clock / launcher_weather` |  |  | device | yes |  |  |  | C-02 Merge, rename "12 or 24-Hour Clock" |
| TL-018 | Quick Settings | Weather Units | Choice | `launcher_clock / launcher_weather` |  |  | device | yes |  |  |  | Keep |
| TL-019 | Quick Settings | Weather Location | Choice | `launcher_clock / launcher_weather` |  |  | device | yes | `!typingCity` |  |  | Keep |
| TL-020 | Quick Settings | Hidden Tiles | Choice | `launcher_clock / launcher_weather` |  |  | device | yes |  |  |  | Keep |
| TL-021 | Home | Full Hero Carousel | Switch | `layout_settings/modern_hero_landing` | On, Off | On | profile | own list | `selectedLayout == HomeLayout.MODERN` |  |  | Keep |
| TL-022 | Home | Center the First Row Under the Carousel | Switch | `layout_settings/hero_landing_centred_row` | On, Off | Off | profile | own list | `selectedLayout == HomeLayout.MODERN` |  |  | Keep |
| TL-023 | Home | Fullscreen Hero Backdrop | Switch | `profile:layout_settings/modern_hero_full_screen_backdrop` | On, Off | Off | profile | yes | `selectedLayout == HomeLayout.MODERN` |  | FolderDetailViewModel, FolderDetailViewModelLayout, FolderDetailViewModelLoad +4 | Keep |
| TL-024 | Home | Focused Item Gradient | Switch | `profile:layout_settings/classic_focus_gradient_enabled` | On, Off | Off | profile | yes | `selectedLayout == HomeLayout.CLASSIC` |  | FolderDetailScreen, FolderDetailViewModel, FolderDetailViewModelLayout +4 | Keep |
| TL-025 | Home | Show Hero Section | Switch | `profile:layout_settings/hero_section_enabled` | On, Off | On | profile | yes | `selectedLayout != HomeLayout.MODERN` |  | OnDemandHomeScreen, FolderDetailViewModelLayout, ClassicHomeContent +6 | Keep |
| TL-026 | Home | Overall Ratings | Switch | `profile:layout_settings/home_imdb_ratings_visibility` | On, Off |  | profile | yes |  |  | CalendarRepository, DiscoverReadyMixBuilder, AskKeyVault +38 | Keep |
| TL-027 | Posters & Cards | Show Poster Labels | Switch | `profile:layout_settings/modern_poster_labels_enabled` | On, Off | Off | profile | yes | `selectedLayout == HomeLayout.MODERN` |  | FolderDetailViewModel, FolderDetailViewModelLayout, FolderDetailViewModelLoad +1 | Keep |
| TL-028 | Posters & Cards | Show Poster Labels | Switch | `profile:layout_settings/poster_labels_enabled` | On, Off | On | profile | yes | `selectedLayout != HomeLayout.MODERN` |  | OnDemandHomeScreen, CatalogSeeAllScreen, FolderDetailViewModel +12 | Keep |
| TL-029 | Home | Show Addon Name | Switch | `profile:layout_settings/catalog_addon_name_enabled` | On, Off | On | profile | yes | `selectedLayout != HomeLayout.MODERN` |  | OnDemandHomeScreen, CatalogSeeAllScreen, FolderDetailViewModel +9 | Keep |
| TL-030 | Home | Show Catalog Type | Switch | `profile:layout_settings/catalog_type_suffix_enabled` | On, Off | On | profile | yes |  |  | OnDemandHomeScreen, FolderDetailScreen, FolderDetailViewModel +10 | Keep |
| TL-031 | Text & Size | Interface Size | Slider | `launcher_home_size` |  |  | device | no |  |  |  | C-07 Rename |
| TL-032 | Text & Size | Text Size | Slider | `launcher_home_size` |  |  | device | no |  |  |  | Keep |
| TL-033 | Posters & Cards | Collection Item Preview | Switch | `profile:layout_settings/collection_item_preview_enabled` | On, Off | Off | profile | yes |  |  | FolderDetailScreen, FolderDetailViewModel, FolderDetailViewModelLoad +1 | Keep |
| TL-034 | Home; Title Pages | Background Mode | Choice | `profile:layout_settings/home_background_mode` |  |  | profile | yes |  |  | FolderDetailViewModel, FolderDetailViewModelLayout, FolderDetailViewModelLoad +4 | Keep |
| TL-035 | Posters & Cards | Expand Focused Poster to Backdrop | Switch | `profile:layout_settings/focused_poster_backdrop_expand_enabled` | On, Off | On | profile | yes, performance: off until chosen |  |  | CatalogRowSection, ContentCard, FolderDetailScreen +10 | Keep |
| TL-036 | Posters & Cards | Backdrop Expand Delay | Slider | `profile:layout_settings/focused_poster_backdrop_expand_delay_seconds` |  | 3 | profile | yes, performance: off until chosen | `focusedPosterBackdropExpandEnabled` |  | CatalogRowSection, ContentCard, FolderDetailScreen +8 | Keep |
| TL-037 | Posters & Cards | Width | Choice | `profile:layout_settings/poster_card_width_dp` |  | 126 | profile | yes |  |  | OnDemandHomeScreen, HomeCardSize, PageCards +16 | Keep |
| TL-038 | Posters & Cards | Corner Radius | Choice | `profile:layout_settings/poster_card_corner_radius_dp` |  | asStateFlow() | profile | yes |  |  | OnDemandHomeScreen, HomeCardSize, PageCards +23 | Keep |
| TL-039 | Posters & Cards | Landscape Poster Mode | Switch | `profile:layout_settings/modern_landscape_posters_enabled` | On, Off | Off | profile | yes |  |  | MainActivity, OnDemandHomeScreen, FolderDetailViewModel +6 | Keep |
| TL-040 | Posters & Cards | Always Backdrop with Logo for Landscape Posters | Switch | `profile:layout_settings/always_show_landscape_clearlogo` | On, Off | Off | profile | yes |  |  | MainActivity, FolderDetailViewModel, FolderDetailViewModelLayout +9 | Keep |
| TL-041 | Posters & Cards | Show "In Library" Badge | Switch | `layout_settings/show_library_badge` | On, Off | On | profile | own list |  |  |  | Keep |
| TL-042 | Posters & Cards | Configure Via Phone | Button |  |  |  |  |  |  |  |  | Keep |
| TL-043 | Posters & Cards | Clear | Button |  |  |  |  |  |  |  |  | Keep |
| TL-044 | Posters & Cards: Card Depth Effect | Enable Depth Effect | Switch | `profile:layout_settings/card_depth_enabled` | On, Off | On | profile | yes, performance: off until chosen |  |  | MainActivity, MainUiPrefs, CatalogRowSection +11 | Keep |
| TL-045 | Posters & Cards: Card Depth Effect | Edge Glow | Choice | `profile:layout_settings/card_depth_edge_strength` |  |  | profile | yes, performance: off until chosen | `enabled` |  | CardDepthStyle, CardDepthEffect | Keep |
| TL-046 | Posters & Cards: Card Depth Effect | Top Sheen | Choice | `profile:layout_settings/card_depth_sheen_strength` |  |  | profile | yes, performance: off until chosen | `enabled` |  | CardDepthStyle, CardDepthEffect | Keep |
| TL-047 | Posters & Cards: Card Depth Effect | Edge Coverage | Choice | `profile:layout_settings/card_depth_edge_coverage` |  |  | profile | yes, performance: off until chosen | `enabled` |  | CardDepthStyle, CardDepthEffect | Keep |
| TL-048 | Posters & Cards: Card Depth Effect | Fine-tune | Button |  |  |  |  |  | `enabled` |  |  | Keep |
| TL-049 | Posters & Cards: Card Depth Effect | Edge Glow | Slider | `profile:layout_settings/card_depth_edge_strength` |  |  | profile | yes, performance: off until chosen |  |  | CardDepthStyle, CardDepthEffect | Keep |
| TL-050 | Posters & Cards: Card Depth Effect | Sheen | Slider | `profile:layout_settings/card_depth_sheen_strength` |  |  | profile | yes, performance: off until chosen |  |  | CardDepthStyle, CardDepthEffect | Keep |
| TL-051 | Posters & Cards: Card Depth Effect | Edge Coverage | Slider | `profile:layout_settings/card_depth_edge_coverage` |  |  | profile | yes, performance: off until chosen |  |  | CardDepthStyle, CardDepthEffect | Keep |
| TL-052 | Posters & Cards | Page | Choice | `layout_settings/page_cards` |  |  | profile | own list |  |  |  | Keep |
| TL-053 | Posters & Cards | Width | Choice | `layout_settings/page_cards` |  |  | profile | own list |  |  |  | Keep |
| TL-054 | Posters & Cards | Corner Radius | Choice | `layout_settings/page_cards` |  |  | profile | own list |  |  |  | Keep |
| TL-055 | Title Pages | Episode Options Overlay | Choice | `profile:layout_settings/episode_options_overlay_style` | BLUR, ARTWORK, NONE | BLUR | profile | yes |  |  | CalendarRepository, DiscoverReadyMixBuilder, AskKeyVault +38 | Keep |
| TL-056 | Title Pages | Season Posters | Switch | `profile:layout_settings/detail_season_posters_enabled` | On, Off | Off | profile | yes |  |  | MetaDetailsViewModelObserve | Keep |
| TL-057 | Title Pages | Blur Unwatched Episodes | Switch | `profile:layout_settings/blur_unwatched_episodes` | On, Off | Off | profile | yes, performance: off until chosen |  |  | ContinueWatchingSection, GridContinueWatchingSection, CalendarAgendaView +23 | Keep |
| TL-058 | Title Pages | Episode Ratings | Choice | `profile:layout_settings/detail_imdb_ratings_visibility` | SHOW_ALL, HIDE_UNWATCHED_EPISODES, HIDE_EPISODES, HIDE_ALL | SHOW_ALL | profile | yes |  |  | CalendarRepository, DiscoverReadyMixBuilder, AskKeyVault +38 | Keep |
| TL-059 | Title Pages: Streams | Size Badges | Switch | `profile:stream_badge_settings/show_file_size_badges` | On, Off | On | profile | yes |  |  | StreamBadgeConfigServer, StreamBadgeSettings, BuiltInUsenetService +9 | Keep |
| TL-060 | Title Pages: Streams | Badge Position | Choice | `profile:stream_badge_settings/stream_badge_placement` | TOP, BOTTOM | BOTTOM | profile | yes |  |  | StreamBadgeConfigServer, StreamBadgeWebPage, StreamBadgeSettings +8 | Keep |
| TL-061 | Title Pages: Streams | Fusion Badge URLs | Opens a page |  |  |  |  |  |  |  |  | Keep |
| TL-062 | Title Pages: Streams | Show in Player | Switch | `profile:stream_badge_settings/show_badges_in_player` | On, Off | Off | profile | yes |  |  | StreamBadgeSettings, PlayerRuntimeController | Keep |
| TL-063 | Title Pages: Streams | Player Badges | Choice | `profile:stream_badge_settings/player_badge_source` |  | Off | profile | yes | `streamBadgeUiState.showInPlayer && streamBadgeUiState.rules.hasImport` |  | StreamBadgeSettings, PlayerRuntimeController | Keep |
| TL-064 | Title Pages: Streams | Addon Logo | Switch | `profile:stream_badge_settings/show_addon_logo` | On, Off | On | profile | yes |  |  | StreamBadgeSettings, Skeletons, EpisodesSidePanel +8 | Keep |
| TL-065 | Apps | Apps Home Row Style | Choice | `launcher_apps_row, launcher_app_tile_shape` |  |  | profile | yes |  |  |  | Keep |
| TL-066 | Apps | Apps Menu Style | Choice | `launcher_apps_row, launcher_app_tile_shape` |  |  | profile | yes |  |  |  | Keep |
| TL-067 | Apps | App Names | Choice | `launcher_apps_row, launcher_app_tile_shape` |  |  | profile | yes | `tileShape.usesIcon && tileShape != AppTileShape.PILL` |  |  | Keep |
| TL-068 | Apps | Apps Row Card Size | Choice | `launcher_apps_row, launcher_app_tile_shape` |  |  | profile | yes |  |  |  | Keep |
| TL-069 | Apps | Apps Row Orientation | Choice | `launcher_apps_row, launcher_app_tile_shape` |  |  | profile | yes |  |  |  | Keep |
| TL-070 | Apps | App Background | Choice | `launcher_apps_row, launcher_app_tile_shape` |  |  | profile | yes |  |  |  | Keep |
| TL-071 | Apps | Custom Picture | Choice | `launcher_apps_row, launcher_app_tile_shape` |  |  | profile | yes | `background == AppsBackdropMode.CUSTOM` |  |  | Keep |
| TL-072 | Apps | Icon Pack | Choice | `launcher_apps_row, launcher_app_tile_shape` |  |  | profile | yes |  |  |  | Keep |
| TL-073 | Live TV & Sports | Guide & Sports Background | Choice | `live/guide_backdrop` |  | auto | profile | yes |  | guide gear panel | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +399 | Keep |
| TL-074 | Live TV & Sports | Darkness | Choice | `live/guide_info_background` |  | darker | profile | yes |  | guide gear panel | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +400 | Keep |
| TL-075 | Live TV & Sports | Interface Size | Choice | `live/guide_size` |  | default | profile | yes |  |  | ModernKit, LiveTvStartup | C-07 Rename |
| TL-076 | Live TV & Sports | Full Screen Info Bar | Choice | `live/modern_full_bar` |  | fade | profile | own list |  |  |  | Keep |
| TL-077 | Live TV & Sports | Country Flags on Categories | Switch | `live/modern_flags` | On, Off | On | profile | own list |  |  |  | Keep |
| TL-078 | Live TV & Sports | Show Info Panel | Switch | `live/show_program_details` | On, Off | On | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, SportsScreen +6 | Keep |
| TL-079 | Live TV & Sports | Show Preview Window | Switch | `live/show_preview` | On, Off | On | profile | yes, performance: off until chosen |  | guide gear panel | MuiCalendar, MuiCalendarPhone, HomeLiveRowSection +175 | Keep |
| TL-080 | Live TV & Sports | Smaller Info Panel & Preview | Switch | `live/small_header` | On, Off | Off | profile | yes |  | guide gear panel | MuiGuide, MuiGuideInfoPanel, MuiLiveTv +2 | Keep |
| TL-081 | Live TV & Sports | Show Posters | Switch | `live/show_posters` | On, Off | On | profile | yes |  | guide gear panel | MuiGuideInfoPanel, VodDownloads, LiveTvGuideGrid +8 | Keep |
| TL-082 | Live TV & Sports | Show Playlist Name in Info Panel | Switch | `live/show_playlist_in_info` | On, Off | On | profile | yes |  | guide gear panel | MuiGuideInfoPanel, LiveTvGuideScreen | Keep |
| TL-083 | Live TV & Sports | Show Channel Name & Logo | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-084 | Live TV & Sports | Show LIVE & Catch-up Tags | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-085 | Live TV & Sports | Show Title | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-086 | Live TV & Sports | Show Start & End Time | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-087 | Live TV & Sports | Show Time Left | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-088 | Live TV & Sports | Show Category | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-089 | Live TV & Sports | Show Progress Bar | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-090 | Live TV & Sports | Show Description | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  | guide gear panel | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-091 | Live TV & Sports | Info Panel Artwork | Switch | `live/guide_info_hidden` | On, Off |  | profile | yes |  |  | MuiGuideInfoPanel, MuiLiveTv, LiveTvGuideGrid | C-03 Group |
| TL-092 | Live TV & Sports | Show Channel Names | Switch | `live/show_channel_names` | On, Off | On | profile | yes |  |  | MuiGuideNameColumn, MuiLiveTv, LiveTvGuideGrid +2 | C-13 Merge |
| TL-093 | Live TV & Sports | Detailed Rows | Switch | `live/detailed_guide_rows` | On, Off | Off | profile | own list | `showChannelNames` |  |  | C-13 Merge |
| TL-094 | Live TV & Sports | Two-Line Channel Names | Switch | `live/two_line_channel_names` | On, Off | Off | profile | yes | `!detailedGuideRows and showChannelNames` |  | MuiGuideNameColumn, MuiLiveTv, LiveTvGuideGrid +1 | C-13 Merge |
| TL-095 | Live TV & Sports | Show Channel Numbers | Switch | `live/show_channel_numbers` | On, Off | On | profile | yes |  |  | MuiGuideInfoPanel, MuiGuideNameColumn, MuiLiveTv +4 | C-16 Group |
| TL-096 | Live TV & Sports | Show Channel Logos | Switch | `live/show_channel_logos` | On, Off | On | profile | yes |  |  | MuiGuideInfoPanel, MuiGuideNameColumn, MuiLiveTv +4 | C-16 Group |
| TL-097 | Live TV & Sports | Outline the Playing Channel | Switch | `live/mark_playing_channel` | On, Off | On | profile | yes |  |  | MuiGuideNameColumn, MuiLiveTv, LiveTvGuideGrid | C-16 Group |
| TL-098 | Live TV & Sports | Show Times in the Guide | Switch | `live/show_program_times` | On, Off | Off | profile | yes |  |  | MuiGuide, LiveTvGuideGrid, LiveTvGuideScale | C-16 Group |
| TL-099 | Live TV & Sports | Show Episode Numbers | Switch | `live/show_episode_numbers` | On, Off | On | profile | yes |  | guide gear panel | MuiGuideInfoPanel, LiveTvGuideGrid, LiveTvGuideScreen +2 | C-16 Group |
| TL-100 | Live TV & Sports | Show the "Now" Line | Switch | `live/show_now_line` | On, Off | On | profile | own list |  |  |  | C-16 Group |
| TL-101 | Live TV & Sports | Quality Badges | Switch | `live/show_quality_badges` | On, Off | On | profile | yes |  |  | MuiGuide, MuiGuideNameColumn, MuiLiveTv +1 | C-16 Group |
| TL-102 | Live TV & Sports | Frame Rate on the Info Bar | Switch | `live/show_frame_rate` | On, Off | On | profile | yes, performance: off until chosen |  |  | LiveTvPlayerScreen | Keep |
| TL-103 | Live TV & Sports | 24-Hour Clock | Switch | `live/clock_24h` | On, Off | Off | profile | yes |  | guide gear panel | AlertSources, CalendarLiveMenu, CalendarViewModel +19 | C-02 Merge |
| TL-104 | Live TV & Sports | Card Shape | Choice | `live/launcher_card_shape` |  |  | profile | yes |  |  | LiveTvLauncherRows | Keep |
| TL-105 | Player & Subtitles | Subtitle Appearance | Opens a page |  |  |  |  |  |  |  |  | Keep |
| TL-106 | Player & Subtitles | Separate HDR / Dolby Vision Style | Switch | `profile:player_settings/subtitle_hdr_style_enabled` | On, Off | Off | profile | yes, performance: off until chosen |  |  | PlayerUiState | Keep |
| TL-107 | Player & Subtitles | HDR Text Color | Choice | `profile:player_settings/subtitle_hdr_text_color` |  | toArgb() | profile | yes, performance: off until chosen | `hdrStyleEnabled` |  |  | Keep |
| TL-108 | Player & Subtitles | HDR Brightness | Slider | `profile:player_settings/subtitle_hdr_brightness` |  | HDR_BRIGHTNESS_DEFAULT | profile | yes, performance: off until chosen | `hdrStyleEnabled` |  | SubtitleSelectionStyleRail, SubtitleStyleSidePanel | Keep |
| TL-109 | Player & Subtitles | Dim Player Controls on HDR | Switch | `profile:player_settings/subtitle_hdr_dim_player_controls` | On, Off | Off | profile | yes, performance: off until chosen | `hdrStyleEnabled` |  |  | Keep |
| TL-110 | Player & Subtitles: Subtitle Appearance | Font | Choice | `profile:player_settings/subtitle_font_id` |  | DEFAULT | profile | yes |  |  | TrailerPlayer, PlayerRuntimeControllerPlaybackEvents, PlayerSubtitleLift +5 | Keep |
| TL-111 | Player & Subtitles: Subtitle Appearance | Size | Slider | `profile:player_settings/subtitle_size` |  | 120 | profile | yes |  |  | CloudflareKiller, StalkerClient, StalkerWire +1238 | Keep |
| TL-112 | Player & Subtitles: Subtitle Appearance | Bold | Switch | `profile:player_settings/subtitle_bold` | On, Off | Off | profile | yes |  |  | NuvioOverlay, TrailerPlayer, HomeTopBarHeader +11 | Keep |
| TL-113 | Player & Subtitles: Subtitle Appearance | Text Color | Choice | `profile:player_settings/subtitle_text_color` |  | toArgb() | profile | yes |  |  | StreamBadgeRules, BuiltInUsenetService, Stream +29 | Keep |
| TL-114 | Player & Subtitles: Subtitle Appearance | Text Opacity | Slider | `profile:player_settings/subtitle_text_color` |  | toArgb() | profile | yes |  |  | StreamBadgeRules, BuiltInUsenetService, Stream +29 | Keep |
| TL-115 | Player & Subtitles: Subtitle Appearance | Background Color | Choice | `profile:player_settings/subtitle_background_color` |  | toArgb() | profile | yes |  |  | MainSidebarLegacy, ModernSidebarBlurPanel, SidebarGlassEffect +17 | Keep |
| TL-116 | Player & Subtitles: Subtitle Appearance | Background Opacity | Slider | `profile:player_settings/subtitle_background_color` |  | toArgb() | profile | yes |  |  | MainSidebarLegacy, ModernSidebarBlurPanel, SidebarGlassEffect +17 | Keep |
| TL-117 | Player & Subtitles: Subtitle Appearance | Corner Roundness | Slider | `profile:player_settings/subtitle_background_radius` |  | 0 | profile | yes |  |  | StyledSubtitle, SubtitleStyleRailCards | Keep |
| TL-118 | Player & Subtitles: Subtitle Appearance | Outline | Switch | `profile:player_settings/subtitle_outline_enabled` | On, Off | On | profile | yes |  |  | TrailerPlayer, NuvioMpvSurfaceView, PlayerSecondSubtitles +5 | Keep |
| TL-119 | Player & Subtitles: Subtitle Appearance | Outline Color | Choice | `profile:player_settings/subtitle_outline_color` |  | toArgb() | profile | yes | `outlineEnabled` |  | StreamBadgeChips, TrailerPlayer, NuvioMpvSurfaceView +5 | Keep |
| TL-120 | Player & Subtitles: Subtitle Appearance | Outline Width | Slider | `profile:player_settings/subtitle_outline_width` |  | OUTLINE_WIDTH_DEFAULT | profile | yes | `outlineEnabled` |  | NuvioMpvSurfaceView, StyledSubtitle | Keep |
| TL-121 | Player & Subtitles: Subtitle Appearance | Drop Shadow | Switch | `profile:player_settings/subtitle_shadow_enabled` | On, Off | Off | profile | yes, performance: off until chosen |  |  | TrailerPlayer, StyledSubtitle, SubtitleStyleRailCards | Keep |
| TL-122 | Player & Subtitles: Subtitle Appearance | Shadow Opacity | Slider | `profile:player_settings/subtitle_shadow_opacity` |  | SHADOW_OPACITY_DEFAULT | profile | yes, performance: off until chosen | `shadowEnabled` |  | TrailerPlayer, StyledSubtitle, SubtitleStyleRailCards | Keep |
| TL-123 | Player & Subtitles: Subtitle Appearance | Shadow Size | Slider | `profile:player_settings/subtitle_shadow_size` |  | SHADOW_SIZE_DEFAULT | profile | yes, performance: off until chosen | `shadowEnabled` |  | StyledSubtitle, SubtitleStyleRailCards | Keep |
| TL-124 | Player & Subtitles: Subtitle Appearance | Vertical Offset | Slider | `profile:player_settings/subtitle_vertical_offset` |  | 5 | profile | yes |  |  | FolderDetailScreen, NuvioMpvSurfaceView, PlayerSecondSubtitles +4 | Keep |
| TL-125 | Player & Subtitles | Loading Overlay | Switch | `profile:player_settings/loading_overlay_enabled` | On, Off | On | profile | yes |  |  | PlayerRuntimeControllerDiscTitles, PlayerRuntimeControllerEngineFailover, PlayerRuntimeControllerErrorRecovery +8 | Keep |
| TL-126 | Player & Subtitles | Show Loading Status | Switch | `profile:player_settings/show_player_loading_status` | On, Off | On | profile | yes |  |  | PlayerLoadingDiagnostics, PlayerRuntimeControllerObservers, PlayerScreen +4 | Keep |
| TL-127 | Player & Subtitles | Pause Overlay | Switch | `profile:player_settings/pause_overlay_enabled` | On, Off | On | profile | yes |  |  | PlayerRuntimeControllerObservers, PlayerRuntimeControllerOverlays, PlayerUiState | Keep |
| TL-128 | Player & Subtitles | OSD Clock | Switch | `profile:player_settings/osd_clock_enabled` | On, Off | On | profile | yes |  |  | PlayerRuntimeControllerObservers, PlayerScreen, PlayerUiState | C-24 Rename |
| TL-129 | Screensaver | Ambient Mode | Switch | `profile:ambient_mode_settings/ambient_enabled` | On, Off | On | profile | yes, performance: off until chosen |  |  | AmbientModeViewModel | Keep |
| TL-130 | Screensaver | Screensaver During Music | Switch | `ambient_show_during_music` | On, Off | Off | device | no | `enabled` |  |  | Keep |
| TL-131 | Screensaver | Start After | Choice | `profile:ambient_mode_settings/ambient_timeout_minutes` |  | DEFAULT_TIMEOUT_MINUTES | profile | yes | `enabled` |  | AmbientModeSettings, AmbientModeHost | Keep |
| TL-132 | Screensaver | Allow TV to Sleep | Switch | `profile:ambient_mode_settings/ambient_allow_tv_sleep` | On, Off | Off | profile | yes | `enabled` |  | AmbientModeSettings, AmbientModeHost | Keep |
| TL-133 | Screensaver | Show Each Background | Choice | `profile:ambient_mode_settings/ambient_slide_hold_seconds` |  | DEFAULT_SLIDE_HOLD_SECONDS | profile | yes | `enabled` |  | AmbientModeSettings, AmbientModeHost, AmbientSlideshow | Keep |
| TL-134 | Screensaver | Pictures From | Choice | `ambient_mode_settings (use photos)` |  | Off | device | no | `enabled` |  |  | Keep |
| TL-135 | Screensaver | Artwork From | Choice | `profile:ambient_mode_settings/ambient_artwork_from` |  | DEFAULT | profile | yes | `!usePhotos and enabled` |  | AmbientModeSettings, AmbientModeViewModel, AmbientSlideLoader | Keep |
| TL-136 | Screensaver | Catalogs | Choice | `profile:ambient_mode_settings/ambient_catalog_keys` |  | emptyList() | profile | yes | `AmbientArtworkSource.CATALOGS in artworkFrom and !usePhotos and enabled` |  | AmbientModeSettings, AmbientModeViewModel, AmbientSlideLoader +1 | Keep |
| TL-137 | Screensaver | Photo Album | Choice | `ambient_mode_settings (photo album)` |  | null | device | no | `granted and enabled` |  |  | Keep |
| TL-138 | Screensaver | Allow Access | Button |  |  |  |  |  | `enabled` |  |  | Keep |
| TL-139 | Home | Home Layout | Choice | `profile:layout_settings/selected_layout` | MODERN, CLASSIC, GRID |  | profile | yes |  |  |  | Keep |
| TL-140 | Sidebar | Sidebar Style | Choice | `profile:layout_settings/modern_sidebar_enabled` | Modern, Classic |  | profile | yes |  |  | MainActivity, MainUiPrefs, LiveTvViewModel | Keep |
| TL-141 | Posters & Cards | Continue Watching Card Style | Choice | `profile:layout_settings/continue_watching_card_style` |  |  | profile | yes |  |  |  | Keep |
| TL-142 | Settings | Settings Style | Choice | `profile:theme_settings/settings_ui_style` |  |  | profile | yes |  |  |  | Keep |
| TL-143 | Posters & Cards: Card Depth Effect | Depth on Posters | Switch | `profile:layout_settings/card_depth_posters_enabled` | On, Off |  | profile | yes, performance: off until chosen |  |  | CardDepthStyle | Keep |
| TL-144 | Posters & Cards: Card Depth Effect | Depth on Continue Watching | Switch | `profile:layout_settings/card_depth_continue_watching_enabled` | On, Off |  | profile | yes, performance: off until chosen |  |  | CardDepthStyle, HomeWithoutAddons, ClassicHomeContent +8 | Keep |
| TL-145 | Posters & Cards: Card Depth Effect | Depth on Episodes | Switch | `profile:layout_settings/card_depth_episode_cards_enabled` | On, Off |  | profile | yes, performance: off until chosen |  |  | CardDepthStyle | Keep |
| TL-146 | Posters & Cards: Card Depth Effect | Depth on Cast | Switch | `profile:layout_settings/card_depth_cast_enabled` | On, Off |  | profile | yes, performance: off until chosen |  |  | CardDepthStyle | Keep |
| TL-147 | Posters & Cards: Card Depth Effect | Depth on Trailers | Switch | `profile:layout_settings/card_depth_trailers_enabled` | On, Off |  | profile | yes, performance: off until chosen |  |  | CardDepthStyle | Keep |
| TL-148 | Posters & Cards | Custom Poster Link | Choice | `profile:layout_settings/custom_poster_url_pattern` |  |  | profile | yes |  |  | DiscoverArtwork, TvRecommendationManager, CatalogRepositoryImpl +14 | Keep |
| TL-149 | Posters & Cards | Custom Posters on These Screens | Choice | `profile:layout_settings/custom_poster_enabled_screens` | screens |  | profile | yes |  |  | DiscoverArtwork, TvRecommendationManager, CatalogRepositoryImpl +14 | Keep |

## Home Content

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| HC-001 | Home Screen Rows | Hide Unreleased Content | Switch | `profile:layout_settings/hide_unreleased_content` | On, Off | Off | profile | yes |  |  | AmbientSlideLoader, FolderDetailViewModel, FolderDetailViewModelLayout +12 | Keep |
| HC-002 | Home Screen Rows | Auto-scroll Descriptions | Switch | `profile:layout_settings/hero_description_auto_scroll_enabled` | On, Off | Off | profile | yes |  |  | FolderDetailViewModel, FolderDetailViewModelLayout, FolderDetailViewModelLoad +6 | Keep |
| HC-003 | Home Screen Rows: Row Names | Playlist Name in Row Titles | Switch | `live/playlists` | On, Off |  | device | yes |  |  | StalkerClient, StalkerGuideRecovery, StalkerWire +1278 | Keep |
| HC-004 | Home Screen Rows: Live TV Row | Show the Live TV Row | Switch | `live/home_row_hidden_profiles` | On, Off |  | device | yes |  |  | HomePreview, HomeRowsSetupViewModel, LiveTvHomeRow | Keep |
| HC-005 | Home Screen Rows: Live TV Row | Channels in the Row | Choice | `live/home_row_source` |  |  | profile | yes | `shown` |  | HomeRowChannels, HomeRowDialogs, LiveTvHomeRow +3 | Keep |
| HC-006 | Home Screen Rows: Live TV Row | Row Title | Choice | `live/home_row_title` |  |  | profile | yes | `shown` |  | HomeRowDialogs, LiveTvHomeRow, MuiCategoryOptions +38 | Keep |
| HC-007 | Home Screen Rows: Live TV Row | Row Order | Choice | `live/home_row_sort` |  |  | profile | yes | `shown` |  | HomeRowChannels, HomeRowDialogs, LiveTvHomeRowViewModel +2 | Keep |
| HC-008 | Home Screen Rows: Live TV Row | Hide Channels with No Listings | Switch | `live/home_row_hide_placeholders` | On, Off | On | profile | yes | `shown` |  | HomeMusicRowChoices, HomeRowChannels, HomeRowDialogs +24 | Keep |
| HC-009 | Home Screen Rows: Live TV Row | OK Opens the Guide | Switch | `live/home_row_opens_guide` | On, Off | Off | profile | yes | `shown` |  | HomeMusicRowChoices, HomeRowDialogs, LiveTvHomeRow +23 | Keep |
| HC-010 | Home Screen Rows: Live TV Row | Show What's Next | Switch | `live/home_row_show_next` | On, Off | Off | profile | yes | `shown` |  | HomeMusicRowChoices, HomeRowDialogs, LiveTvHomeRow +23 | Keep |
| HC-011 | Home Screen Rows: Live TV Row | Compact Cards | Switch | `live/home_row_compact` | On, Off | Off | profile | yes | `shown` |  | HomeMusicRowChoices, HomeRowDialogs, LiveTvHomeRow +23 | Keep |
| HC-012 | Home Screen Rows | Add a Row | Button |  |  |  |  |  |  |  |  | Keep |
| HC-013 | Home Screen Rows | Live TV Row | Choice | `live/home_row_hidden_profiles` |  |  | device | yes |  |  | HomePreview, HomeRowsSetupViewModel, LiveTvHomeRow | Keep |
| HC-014 | Home Screen Rows | Row Names | Choice | `live/home_row_playlist_names` |  |  | profile | yes |  |  | HomeRows, HomeRowsSetupViewModel | Keep |
| HC-015 | Home Screen Rows | Collections | Opens a page |  |  |  |  |  |  |  |  | Keep |
| HC-016 | Home Screen Rows | Follow Addons Order | Switch | `profile:layout_settings/follow_addons_order` | On, Off | Off | profile | yes |  |  | AddonConfigServer, AddonConfigServerModels, AddonWebPage +2 | Keep |
| HC-017 | Home Screen Rows: options of one row | Row Name | Choice | `live/home_live_rows (one value)` |  |  | profile | yes |  |  |  | Keep |
| HC-018 | Home Screen Rows: options of one row | Titles from | Choice | `live/home_live_rows (one value)` |  |  | profile | yes | `!saved) item(key = "source"` |  |  | Keep |
| HC-019 | Home Screen Rows: options of one row | Show Games Starting Soon | Switch | `live/home_live_rows (one value)` | On, Off |  | profile | yes | `sports` |  |  | Keep |
| HC-020 | Home Screen Rows: options of one row | Pressing OK | Choice | `live/home_live_rows (one value)` |  |  | profile | yes | `sports` |  |  | Keep |
| HC-021 | Home Screen Rows: options of one row | Order | Choice | `live/home_live_rows (one value)` |  |  | profile | yes |  |  |  | Keep |
| HC-022 | Home Screen Rows: options of one row | Show What's on Next | Switch | `live/home_row_show_next` | On, Off |  | profile | yes |  |  | HomeMusicRowChoices, HomeRowDialogs, LiveTvHomeRow +23 | Keep |
| HC-023 | Home Screen Rows: options of one row | Hide Channels with No Guide | Switch | `live/home_row_hide_placeholders` | On, Off |  | profile | yes |  |  | HomeMusicRowChoices, HomeRowChannels, HomeRowDialogs +24 | Keep |
| HC-024 | Home Screen Rows: options of one row | Pressing OK | Choice | `live/home_live_rows (one value)` |  |  | profile | yes |  |  |  | Keep |
| HC-025 | Home Screen Rows: options of one row | Card Shape | Choice | `live/home_live_rows (one value)` |  |  | profile | yes |  |  |  | Keep |
| HC-026 | Home Screen Rows: options of one row | Remove This Row | Button |  |  |  |  |  |  |  |  | Keep |
| HC-027 | Continue Watching | Show Continue Watching | Switch | `profile:layout_settings/continue_watching_enabled` | On, Off | On | profile | yes |  |  | CardDepthStyle, HomeWithoutAddons, ClassicHomeContent +8 | Keep |
| HC-028 | Continue Watching | Use Episode Thumbnails in Continue Watching | Switch | `profile:layout_settings/use_episode_thumbnails_in_cw` | On, Off | On | profile | yes, performance: off until chosen | `continueWatchingEnabled` |  | CalendarViewModel, ClassicHomeContent, GridHomeContent +4 | Keep |
| HC-029 | Continue Watching | Blur Unwatched in Continue Watching | Switch | `profile:layout_settings/blur_continue_watching_next_up` | On, Off | Off | profile | yes, performance: off until chosen | `useEpisodeThumbnailsInCw and continueWatchingEnabled` |  | CalendarViewModel, HomeViewModel | Keep |
| HC-030 | Continue Watching | Up Next From Furthest Episode | Switch | `profile:layout_settings/next_up_from_furthest_episode` | On, Off | On | profile | yes | `continueWatchingEnabled` |  | MdbListTrackingProgressProvider, TraktTrackingProgressProvider, WatchProgressRepositoryImpl +10 | Keep |
| HC-031 | Continue Watching | Show Unaired Next Up Episodes | Switch | `profile:layout_settings/show_unaired_next_up` | On, Off | On | profile | yes | `continueWatchingEnabled` |  | MetaDetailsViewModelNextToWatch, RewatchRunEpisodeSelection, HomeLibraryPremieres +6 | Keep |
| HC-032 | Continue Watching | Show Premieres in Continue Watching | Switch | `layout_settings/show_premieres_in_cw` | On, Off | On | profile | own list | `continueWatchingEnabled` |  |  | Keep |
| HC-033 | Continue Watching | On Select | Choice | `profile:layout_settings/continue_watching_click_action` | STREAM, DETAILS, DETAILS_FOR_UPCOMING | STREAM | profile | yes | `continueWatchingEnabled` |  | CalendarRepository, DiscoverReadyMixBuilder, AskKeyVault +38 | Keep |
| HC-034 | Continue Watching | Sort Order | Choice | `profile:layout_settings/continue_watching_sort_mode` | DEFAULT, STREAMING_STYLE, SPLIT_UPCOMING | DEFAULT | profile | yes | `continueWatchingEnabled` |  | CalendarRepository, DiscoverReadyMixBuilder, AskKeyVault +38 | Keep |
| HC-035 | Focused Poster | Autoplay Trailer | Switch | `profile:layout_settings/focused_poster_backdrop_trailer_enabled` | On, Off | Off | profile | yes, performance: off until chosen | `focusedPosterHasOptions()` |  | OnDemandHomeScreen, CatalogRowSection, ContentCard +9 | C-20 Move to one Trailers section |
| HC-036 | Focused Poster | Play Trailer Muted | Switch | `profile:layout_settings/focused_poster_backdrop_trailer_muted` | On, Off | On | profile | yes | `focusedPosterBackdropTrailerEnabled and focusedPosterHasOptions()` |  | CatalogRowSection, ContentCard, FolderDetailScreen +12 | C-20 Move to one Trailers section |
| HC-037 | Focused Poster | Continue Trailer in Details | Switch | `profile:layout_settings/focused_poster_trailer_continue_in_details` | On, Off | Off | profile | yes | `focusedPosterBackdropTrailerEnabled and focusedPosterHasOptions()` |  | FolderDetailViewModel, HomeViewModel | C-20 Move to one Trailers section |
| HC-038 | Detail Page | Auto-play Trailers | Switch | `profile:trailer_settings/trailer_enabled` | On, Off | On | profile | yes, performance: off until chosen | `AppFeaturePolicy.inAppTrailerPlaybackEnabled` |  | AmbientModeViewModel | C-20 Move to one Trailers section |
| HC-039 | Detail Page | Play in Background | Switch | `profile:trailer_settings/trailer_play_in_background` | On, Off | Off | profile | yes, performance: off until chosen | `detailPageTrailerAutoplayEnabled and AppFeaturePolicy.inAppTrailerPlaybackEnabled` |  | TrailerPlayerPool, MetaDetailsViewModel, MetaDetailsViewModelObserve +1 | C-20 Move to one Trailers section |
| HC-040 | Detail Page | Pause When Scrolling | Switch | `profile:trailer_settings/trailer_pause_on_scroll` | On, Off | On | profile | yes | `detailPageTrailerPlayInBackground and detailPageTrailerAutoplayEnabled and AppFeaturePolicy.inAppTrailerPlaybackEnabled` |  | MetaDetailsViewModelObserve | C-20 Move to one Trailers section |
| HC-041 | Detail Page | Trailer Delay | Slider | `profile:trailer_settings/trailer_delay_seconds` |  | 7 | profile | yes | `detailPageTrailerAutoplayEnabled and AppFeaturePolicy.inAppTrailerPlaybackEnabled` |  | ContentCard, MetaDetailsViewModelObserve | C-20 Move to one Trailers section |
| HC-042 | Detail Page | 4K Trailers | Switch | `profile:trailer_settings/trailer_allow_4k` | On, Off | On | profile | yes, performance: off until chosen | `AppFeaturePolicy.youTubeTrailerPlaybackEnabled and AppFeaturePolicy.inAppTrailerPlaybackEnabled` |  | TrailerPlayerPool, TrailerVideoPolicy, TrailerService | C-20 Move to one Trailers section |
| HC-043 | Detail Page | Trailer Subtitles | Switch | `profile:trailer_settings/trailer_subtitles_enabled` | On, Off | Off | profile | yes, performance: off until chosen | `AppFeaturePolicy.youTubeTrailerPlaybackEnabled and AppFeaturePolicy.inAppTrailerPlaybackEnabled` |  | TrailerPlayerPool | C-20 Move to one Trailers section |
| HC-044 | Detail Page | Show Trailer Button | Switch | `profile:layout_settings/detail_page_trailer_button_enabled` | On, Off | On | profile | yes, performance: off until chosen |  |  | MetaDetailsViewModelObserve | C-20 Move to one Trailers section |
| HC-045 | Detail Page | Prefer Meta from External Addon | Switch | `profile:layout_settings/prefer_external_meta_addon_detail` | On, Off | Off | profile | yes |  |  |  | Keep |
| HC-046 | Detail Page | Show Full Release Date | Switch | `profile:layout_settings/show_full_release_date` | On, Off | On | profile | yes |  |  | OnDemandHomeScreen, FolderDetailViewModel, FolderDetailViewModelLayout +10 | Keep |
| HC-047 | Focused Poster | Trailer Location | Choice | `profile:layout_settings/focused_poster_backdrop_trailer_playback_target` | EXPANDED_CARD, HERO_MEDIA |  | profile | yes, performance: off until chosen |  |  |  | C-20 Move to one Trailers section |
| HC-048 | Home Screen Rows | Hero Catalogs | Choice | `profile:layout_settings/hero_catalog_keys` | catalogs |  | profile | yes |  |  |  | Keep |
| HC-049 | Home Screen Rows | Catalog Order and Hidden Catalogs | Choice | `profile:layout_settings/home_catalog_order_keys` | catalogs |  | profile | yes |  |  | MdbListLibrarySorter, HomeRows, HomeRowsSetupViewModel +5 | Keep |

## Notifications (phones)

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| NOT-001 |  | Allow Notifications | Switch | `phone_alerts` | On, Off | Off | device | no, this device |  |  |  | Keep |
| NOT-002 |  | Android is blocking Nuvio's notifications | Button |  |  |  |  |  |  |  |  | Keep |
| NOT-003 |  | What to Tell You About (one switch per kind) | Switch | `phone_alerts` | On, Off |  | device | no, this device |  |  |  | Keep |
| NOT-004 |  | nuTube Channels | Choice | `phone_alerts` |  | emptyList() | device | no, this device | `kind == AlertKind.VIDEOS && kind in kinds` |  |  | Keep |
| NOT-005 |  | Quiet Hours | Switch | `phone_alerts` | On, Off | Off | device | no, this device |  |  |  | Keep |
| NOT-006 |  | Start | Opens a page |  |  |  |  |  | `quiet` |  |  | Keep |
| NOT-007 |  | End | Opens a page |  |  |  |  |  | `quiet` |  |  | Keep |

## Sidebar

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| SIDE-001 | Pages | Pinned apps | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes | `com.nuvio.tv.launcher.LauncherMenuOrder.isApp(id)` |  |  | Keep |
| SIDE-002 | Pages | Home | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-003 | Pages | Search | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-004 | Pages | Apps | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-005 | Pages | Library | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-006 | Pages | Discover | Switch | `profile:layout_settings/discover_location` | On, Off |  | profile | yes |  |  | StalkerModels, InnertubeParser, InstalledApps +137 | Keep |
| SIDE-007 | Pages | Calendar | Switch | `live/calendar_in_menu` | On, Off |  | profile | yes |  |  | MainActivity, SidebarPageMenu, PhoneOwnMenu | Keep |
| SIDE-008 | Pages | Live TV | Switch | `live/show_in_sidebar` | On, Off | On | profile | yes |  |  | MainActivity, MainSidebarLegacy, MainSidebarModern +410 | Keep |
| SIDE-009 | Pages | Sports | Switch | `live/sports_in_sidebar` | On, Off | On | profile | yes |  |  | MainActivity | Keep |
| SIDE-010 | Pages | On Demand | Switch | `live/on_demand_enabled` | On, Off |  | profile | yes |  |  | MainActivity, PagesInUse, MuiSearch +5 | Keep |
| SIDE-011 | Pages | Recordings | Switch | `live/recordings_in_sidebar` | On, Off | On | profile | yes |  |  | MainActivity, SidebarPageMenu, PhoneOwnMenu | Keep |
| SIDE-012 | Pages | Downloads | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-013 | Pages | nuTube | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-014 | Pages | Music | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-015 | Pages | Radio | Switch | `live/side_menu_order, live/side_menu_hidden` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-016 | Pages | Open the App On | Choice | `live/open_on` |  |  | profile | yes |  |  | HomeRowDialogs, LiveTvStartup, PhoneOwnMenu +2 | Keep |
| SIDE-017 | Pages | Reset Order | Button |  |  |  |  |  | `phone) startup() item(key = "pages"` |  |  | Keep |
| SIDE-018 | Pages: Discover | Personalized Discover | Switch | `discover store` | On, Off |  | profile | yes |  |  |  | Keep |
| SIDE-019 | Startup & Sync (phone) | Sync Menu Bar With TV | Switch | `this phone` | On, Off |  | device | no, this device |  |  |  | Keep |

## Launcher

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| LAU-001 | App Tiles | Hidden Apps | Choice | `launcher_apps` |  |  | profile | yes |  |  |  | Keep |
| LAU-002 | Home Button | Home Button | Choice | `launcher_now_playing, launcher_apps, launcher_home_sports` |  |  | device | yes |  |  |  | Keep |
| LAU-003 | App Tiles | Show Apps Row on Home | Switch | `launcher_now_playing, launcher_apps, launcher_home_sports` | On, Off |  | device | yes |  |  |  | Keep |
| LAU-004 | Now Playing | Now Playing on Home | Switch | `launcher_now_playing, launcher_apps, launcher_home_sports` | On, Off |  | device | yes |  |  |  | Keep |
| LAU-005 | Now Playing | Continue Music After a Video | Switch | `launcher_now_playing, launcher_apps, launcher_home_sports` | On, Off |  | device | yes |  |  |  | Keep |
| LAU-006 | Now Playing | Now Playing Controls | Choice | `launcher_now_playing, launcher_apps, launcher_home_sports` |  |  | device | yes |  |  |  | Keep |
| LAU-007 | Now Playing | Sports Scores on Home | Switch | `launcher_now_playing, launcher_apps, launcher_home_sports` | On, Off |  | device | yes |  |  |  | C-26 Move to Sports |
| LAU-008 | Now Playing | Show a Dot on the App Playing Audio | Switch | `launcher_now_playing, launcher_apps, launcher_home_sports` | On, Off |  | device | yes |  |  |  | Keep |
| LAU-009 | Now Playing | Playing App Shows in Sidebar | Switch | `launcher_now_playing, launcher_apps, launcher_home_sports` | On, Off |  | device | yes |  |  |  | Keep |
| LAU-010 | Advanced Launcher Options | Navigation Sounds | Switch | `launcher_now_playing, launcher_apps, launcher_home_sports` | On, Off |  | device | yes |  |  |  | Keep |
| LAU-011 | Advanced Launcher Options | Android's Home App | Button |  |  |  |  |  |  |  |  | Keep |
| LAU-012 | Advanced Launcher Options | System Home Settings | Button |  |  |  |  |  |  |  |  | Keep |
| LAU-013 | Advanced Launcher Options | Home Button Override | Choice | `launcher_now_playing, launcher_apps, launcher_home_sports` |  |  | device | yes |  |  |  | Keep |
| LAU-014 | Advanced Launcher Options | Keep Override On | Switch | `launcher_now_playing, launcher_apps, launcher_home_sports` | On, Off |  | device | yes | `setup.isAccessibilityEnabled) VolumeButtonsRow() if (secureGranted` |  |  | Keep |
| LAU-015 | Advanced Launcher Options | Volume Buttons | Choice | `this device` |  |  | device | no, this device |  |  |  | Keep |
| LAU-016 | Advanced Launcher Options | Wake-up Recovery | Switch | `this device` | On, Off |  | device | no, this device |  |  |  | Keep |

## Content & Addons

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| CA-001 |  | Addons | Opens a page |  |  |  |  |  |  |  |  | Keep |
| CA-002 |  | Media Servers | Opens a page |  |  |  |  |  |  |  |  | Keep |
| CA-003 |  | Plugins | Opens a page |  |  |  |  |  | `showPlugins` |  |  | Keep |
| CA-004 | Media Servers: one server | Enabled | Switch | `media server list` | On, Off |  | profile | yes |  |  |  | Keep |
| CA-005 | Media Servers: one server | Use Addon Metadata | Switch | `media server list` | On, Off |  | profile | yes | `provider?.supports(ServerCapability.EXTERNAL_ID_LOOKUP) == true` |  |  | Keep |
| CA-006 | Media Servers: one server | Import Watch Progress | Switch | `media server list` | On, Off |  | profile | yes | `provider?.supports(ServerCapability.USER_STATE_READ) == true` |  |  | Keep |
| CA-007 | Media Servers: one server | Refresh Libraries | Button |  |  |  |  |  |  |  |  | Keep |
| CA-008 | Media Servers: one server | Sign In Again | Button |  |  |  |  |  | `provider != null` |  |  | Keep |
| CA-009 | Media Servers: one server | Remove Server | Button |  |  |  |  |  |  |  |  | Keep |

## Integrations

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| I-001 | Tracking | Trakt | Choice | `trakt_settings / tracking sources` |  |  | profile | yes |  |  |  | Keep |
| I-002 | Tracking | Simkl | Choice | `trakt_settings / tracking sources` |  |  | profile | yes |  |  |  | Keep |
| I-003 | Tracking | MDBList | Choice | `trakt_settings / tracking sources` |  |  | profile | yes |  |  |  | Keep |
| I-004 | Tracking | Library Source | Choice | `profile:trakt_settings/library_source_mode` |  | toCollectionSourceInfo() } | profile | yes |  |  | TrackMatcher, PhoneAlerts, CalendarRepository +129 | Keep |
| I-005 | Tracking | Watch Progress | Choice | `trakt_settings/watch_progress_source` |  |  | profile | yes |  |  |  | Keep |
| I-006 | Tracking | More Like This Source | Choice | `profile:trakt_settings/more_like_this_source` |  |  | profile | yes | `traktConnected // simklConnected` |  | CalendarRepository, DiscoverReadyMixBuilder, AskKeyVault +38 | Keep |
| I-007 | Tracking | Ratings | Choice | `profile:trakt_settings/rating_source` |  |  | profile | yes | `trackingState.availableRatingSources.isNotEmpty()` |  |  | Keep |
| I-008 | Tracking | Continue Watching Window | Choice | `profile:trakt_settings/continue_watching_days_cap` |  | flatMapLatest { pid -> | profile | yes | `traktConnected` |  | TraktTrackingProgressProvider, HomeEpisodeShuffle, HomeViewModelCwPipeline | Keep |
| I-009 | Tracking | Comments | Switch | `profile:trakt_settings/show_meta_comments` | On, Off |  | profile | yes | `traktConnected` |  | MetaDetailsViewModelObserve | Keep |
| I-010 | Tracking | Anime ID Preference | Choice | `profile:trakt_settings/simkl_anime_id_preference` |  | flatMapLatest { pid -> | profile | yes | `simklConnected` |  | SimklAnimeIdPreferenceHolder | Keep |
| I-011 | Tracking | Watched Threshold | Slider | `profile:trakt_settings/simkl_watched_threshold_percent` |  | flatMapLatest { pid -> | profile | yes | `simklConnected` |  | SimklTrackingProgressProvider, SimklTrackingProvider | Keep |
| I-012 | Tracking | Track Rewatches | Choice | `profile:trakt_settings/simkl_rewatch_mode` |  | flatMapLatest { pid -> | profile | yes | `simklConnected` |  | SimklTrackingHistoryWriter, SimklTrackingProvider | Keep |
| I-013 | Tracking | Library Lists | Choice | `trakt_settings / tracking sources` |  |  | profile | yes | `mdbListConnected` |  |  | Keep |
| I-014 | Tracking | Watched Threshold | Slider | `trakt_settings / tracking sources` |  |  | profile | yes | `mdbListConnected` |  |  | Keep |
| I-015 | Tracking | WeTrakr | Choice | `tracking sources` |  |  | profile | yes |  |  |  | Keep |
| I-016 |  | Connected Services | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-017 |  | Usenet | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-018 |  | Metadata enrichment controls | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-019 |  | MDBList Ratings | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-020 |  | Anime intro/outro skip timestamps | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-021 |  | Playback Webhooks | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-022 | Connected Services | Cloud Library | Switch | `profile:debrid_settings/cloud_library_enabled` | On, Off | On | profile | yes |  |  | CloudLibraryRepository, DebridSettings, LibraryViewModel | Keep |
| I-023 | Connected Services | Resolve Playable Links | Switch | `profile:debrid_settings/debrid_enabled` | On, Off | On | profile | yes |  |  | AmbientModeViewModel | Keep |
| I-024 | Connected Services | Resolve With | Choice | `profile:debrid_settings/preferred_resolver_provider_id` |  |  | profile | yes | `canResolvePlayableLinks && resolverProviders.size > 1 && activeResolverProvider != null` |  | CalendarRepository, DiscoverReadyMixBuilder, AskKeyVault +38 | Keep |
| I-025 | Connected Services | Cloud account (one per service) | Choice | `profile:debrid_settings` |  |  | profile | yes |  |  |  | Keep |
| I-026 | Connected Services | Prepare Links | Switch | `profile:debrid_settings/instant_playback_preparation_limit` | On, Off |  | profile | yes, performance: off until chosen | `canResolvePlayableLinks` |  |  | Keep |
| I-027 | Connected Services | Links to Prepare | Choice | `profile:debrid_settings/instant_playback_preparation_limit` |  | 0 | profile | yes, performance: off until chosen | `instantPlaybackPreparationLimit > 0 and canResolvePlayableLinks` |  |  | Keep |
| I-028 | Connected Services | Web Editor | Button |  |  |  |  |  |  |  |  | Keep |
| I-029 | Connected Services | Use for Media Servers | Switch | `profile:debrid_settings/debrid_format_server_results` | On, Off | Off | profile | yes |  |  | ServerStreams, DebridSettings | Keep |
| I-030 | Connected Services | Reset Formatting | Button |  |  |  |  |  |  |  |  | Keep |
| I-031 | Connected Services | Max Results | Choice | `profile:debrid_settings/stream_preferences` |  | DebridStreamPreferences() | profile | yes | `canResolvePlayableLinks` |  | YtMusicRepository, SyllableRuns, TtmlLyrics +768 | Keep |
| I-032 | Connected Services | Sort Results | Choice | `profile:debrid_settings/stream_preferences` |  | DebridStreamPreferences() | profile | yes | `canResolvePlayableLinks` |  | YtMusicRepository, SyllableRuns, TtmlLyrics +768 | Keep |
| I-033 | Connected Services | Per Resolution Limit | Choice | `profile:debrid_settings/stream_preferences` |  | DebridStreamPreferences() | profile | yes | `canResolvePlayableLinks` |  | YtMusicRepository, SyllableRuns, TtmlLyrics +768 | Keep |
| I-034 | Connected Services | Per Quality Limit | Choice | `profile:debrid_settings/stream_preferences` |  | DebridStreamPreferences() | profile | yes | `canResolvePlayableLinks` |  | YtMusicRepository, SyllableRuns, TtmlLyrics +768 | Keep |
| I-035 | Connected Services | Size Range | Choice | `profile:debrid_settings/stream_preferences` |  | DebridStreamPreferences() | profile | yes | `canResolvePlayableLinks` |  | YtMusicRepository, SyllableRuns, TtmlLyrics +768 | Keep |
| I-036 | Connected Services: filters | Preferred Resolutions | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-037 | Connected Services: filters | Required Resolutions | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-038 | Connected Services: filters | Excluded Resolutions | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-039 | Connected Services: filters | Preferred Qualities | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-040 | Connected Services: filters | Required Qualities | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-041 | Connected Services: filters | Excluded Qualities | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-042 | Connected Services: filters | Preferred Visual Tags | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-043 | Connected Services: filters | Required Visual Tags | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-044 | Connected Services: filters | Excluded Visual Tags | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-045 | Connected Services: filters | Preferred Audio Tags | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-046 | Connected Services: filters | Required Audio Tags | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-047 | Connected Services: filters | Excluded Audio Tags | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-048 | Connected Services: filters | Preferred Channels | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-049 | Connected Services: filters | Required Channels | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-050 | Connected Services: filters | Excluded Channels | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-051 | Connected Services: filters | Preferred Encodes | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-052 | Connected Services: filters | Required Encodes | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-053 | Connected Services: filters | Excluded Encodes | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-054 | Connected Services: filters | Preferred Languages | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-055 | Connected Services: filters | Required Languages | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-056 | Connected Services: filters | Excluded Languages | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-057 | Connected Services: filters | Required Release Groups | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-058 | Connected Services: filters | Excluded Release Groups | Choice | `profile:debrid_settings/stream_preferences (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| I-059 | Usenet | Search Built-in Indexers | Switch | `shared:usenet_performance/searchUserAgent` | On, Off |  | device | yes |  |  | AcraApplication, CloudStreamApp, CloudflareKiller +2258 | Keep |
| I-060 | Usenet | Set Up from Phone | Button |  |  |  |  |  |  |  |  | Keep |
| I-061 | Usenet | One source (provider or indexer) | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-062 | Usenet | Add NNTP Provider | Button |  |  |  |  |  |  |  |  | Keep |
| I-063 | Usenet | One source (provider or indexer) | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-064 | Usenet | Add Newznab Indexer | Button |  |  |  |  |  |  |  |  | Keep |
| I-065 | Usenet | Search Lower Priorities Only as Fallback | Switch | `shared:usenet_performance/searchUserAgent` | On, Off |  | device | yes |  |  | AcraApplication, CloudStreamApp, CloudflareKiller +2258 | Keep |
| I-066 | Usenet | Hide Repeated Releases | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-067 | Usenet | Usenet Addon Name | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-068 | Usenet | Result Label Format | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-069 | Usenet | Filters | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-070 | Usenet | Sort Priority | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-071 | Usenet | Edit Sorting from Phone | Button |  |  |  |  |  |  |  |  | Keep |
| I-072 | Usenet | Maximum Results | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-073 | Usenet | Default Fetch Limit | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-074 | Usenet | Show Results as Each Indexer Answers | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-075 | Usenet | Show Available Releases First | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-076 | Usenet | Use Debrid Formatting | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-077 | Usenet | Show Release Names | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-078 | Usenet: Filters | Minimum Resolution | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-079 | Usenet: Filters | Maximum Release Size | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-080 | Usenet: Filters | Maximum Release Age in Days | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-081 | Usenet: Filters | Exclude CAM, Telesync and Screener Releases | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-082 | Usenet: Filters | Exclude Full Blu-ray and DVD Discs | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-083 | Usenet: Filters | Sorting Profile | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-084 | Usenet: Filters | Preferred Language | Choice | `usenet_sources` |  |  | profile | yes | `configuration.ranking.preset !in listOf(StreamRankingPreset.ORIGINAL, StreamRankingPreset.CUSTOM)` |  |  | Keep |
| I-085 | Usenet: Filters | Sort Results | Choice | `usenet_sources` |  |  | profile | yes | `configuration.ranking.preset == StreamRankingPreset.ORIGINAL` |  |  | Keep |
| I-086 | Usenet: one source | Use TLS | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-087 | Usenet: one source | Fetch Limit | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-088 | Usenet: one source | Search Mode | Choice | `shared:usenet_performance/searchUserAgent` |  | null | device | yes |  |  | AcraApplication, CloudStreamApp, CloudflareKiller +2258 | Keep |
| I-089 | Usenet: one source | Reject Conflicting IDs | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-090 | Usenet: one source | Hide Ambiguous Title Matches | Switch | `usenet_sources` | On, Off |  | profile | yes |  |  |  | Keep |
| I-091 | Usenet: one source | Request Timeout | Choice | `usenet_sources` |  |  | profile | yes |  |  |  | Keep |
| I-092 | Usenet: one source | Search/API User-Agent | Choice | `shared:usenet_performance/searchUserAgent` |  | null | device | yes |  |  | AcraApplication, CloudStreamApp, CloudflareKiller +2258 | Keep |
| I-093 | Usenet: one source | NZB Download User-Agent | Choice | `shared:usenet_performance/downloadUserAgent` |  | null | device | yes |  |  | AcraApplication, CloudStreamApp, CloudflareKiller +2258 | Keep |
| I-094 | Usenet: Performance | Allow Self-hosted Servers | Switch | `shared:usenet_performance/allowPrivateNetwork` | On, Off |  | device | yes |  |  | UsenetSettings, UsenetSidecar | Keep |
| I-095 | Usenet: Performance | Search/API User-Agent | Choice | `shared:usenet_performance/searchUserAgent` |  | null | device | yes |  |  | AcraApplication, CloudStreamApp, CloudflareKiller +2258 | Keep |
| I-096 | Usenet: Performance | NZB Download User-Agent | Choice | `shared:usenet_performance/downloadUserAgent` |  | null | device | yes |  |  | AcraApplication, CloudStreamApp, CloudflareKiller +2258 | Keep |
| I-097 | Usenet: Performance | Automatic Usenet Fallback | Switch | `shared:usenet_performance/fallbackEnabled` | On, Off |  | device | yes |  |  | UsenetSettings | Keep |
| I-098 | Usenet: Performance | Maximum Fallback Attempts | Choice | `shared:usenet_performance/fallbackMaxAttempts` |  |  | device | yes |  |  | UsenetSettings | Keep |
| I-099 | Usenet: Performance | Fill Missing Articles | Switch | `shared:usenet_performance/holeFilling` | On, Off |  | device | yes |  |  | UsenetSettings, UsenetSidecar | Keep |
| I-100 | Usenet: Performance | Maximum Missing Articles | Choice | `shared:usenet_performance/maxMissingArticles` |  | 5 | device | yes | `configuration.holeFilling` |  | UsenetSettings, UsenetSidecar | Keep |
| I-101 | Usenet: Performance | Maximum Consecutive Missing Articles | Choice | `shared:usenet_performance/maxConsecutiveMissing` |  |  | device | yes | `configuration.holeFilling` |  | UsenetSettings, UsenetSidecar | Keep |
| I-102 | Usenet: Performance | Prefetch First Usenet Result | Switch | `shared:usenet_performance/prefetchResults` | On, Off |  | device | yes, performance: off until chosen |  |  | UsenetSettings | Keep |
| I-103 | Usenet: Performance | Cache NZB Files | Switch | `shared:usenet_performance/cacheNzb` | On, Off |  | device | yes, performance: off until chosen |  |  | UsenetSettings, UsenetSidecar | Keep |
| I-104 | Usenet: Performance | Fast MKV Startup | Switch | `shared:usenet_performance/fastMkvStartup` | On, Off |  | device | yes, performance: off until chosen |  |  | StalkerGuideRecovery, NuvioApplication, SidebarLabels +37 | Keep |
| I-105 | Usenet: Performance | Fast NZB Fetch | Switch | `shared:usenet_performance/fastNzbFetch` | On, Off |  | device | yes, performance: off until chosen |  |  | UsenetSettings, UsenetSidecar, UsenetStartupDiagnostics | Keep |
| I-106 | Usenet: Performance | Pre-warm Usenet Engine | Switch | `shared:usenet_performance/prewarmOnLaunch` | On, Off |  | device | yes, performance: off until chosen |  |  | UsenetAppLifecycle, UsenetSettings | Keep |
| I-107 | Usenet: Performance | Performance Profile | Choice | `shared:usenet_performance/profile` |  | balanced | device | yes |  |  | StalkerClient, Innertube, MainActivity +253 | Keep |
| I-108 | Usenet: Performance | Read-Ahead Segments | Choice | `shared:usenet_performance/readAhead` |  |  | device | yes, performance: off until chosen |  |  | UsenetSettings, UsenetSidecar | Keep |
| I-109 | Usenet: Performance | Max Connections | Choice | `shared:usenet_performance/maxConnections` |  |  | device | yes, performance: off until chosen |  |  | UsenetSettings, UsenetSidecar | Keep |
| I-110 | TMDB | Enable TMDB Enrichment | Switch | `profile:tmdb_settings/tmdb_enabled` | On, Off | On | profile | yes |  |  | AmbientModeViewModel | Keep |
| I-111 | TMDB | Enable on Modern Home | Switch | `profile:tmdb_settings/tmdb_modern_home_enabled` | On, Off | Off | profile | yes |  |  | TmdbSettings, FolderDetailViewModelLayout, FolderDetailViewModelPreview +2 | Keep |
| I-112 | TMDB | Enrich Continue Watching | Switch | `profile:tmdb_settings/tmdb_enrich_continue_watching` | On, Off | On | profile | yes |  |  | TmdbSettings, HomeViewModelCwEnrichment, HomeViewModelCwPipeline | Keep |
| I-113 | TMDB | Language | Choice | `profile:tmdb_settings/tmdb_language` |  | On | profile | yes |  |  | OfflineRecognizer, StalkerClient, StalkerModels +174 | Keep |
| I-114 | TMDB | Artwork | Switch | `profile:tmdb_settings/tmdb_use_artwork` | On, Off | On | profile | yes |  |  | DiscoverArtwork, MetaPreviewEnricher, TmdbSettings +8 | C-11 Group |
| I-115 | TMDB | Basic Info | Switch | `profile:tmdb_settings/tmdb_use_basic_info` | On, Off | On | profile | yes |  |  | MetaPreviewEnricher, TmdbSettings, AmbientSlideLoader +7 | C-11 Group |
| I-116 | TMDB | Details | Switch | `profile:tmdb_settings/tmdb_use_details` | On, Off | On | profile | yes |  |  | MetaPreviewEnricher, TmdbSettings, AmbientSlideLoader +5 | C-11 Group |
| I-117 | TMDB | Credits | Switch | `profile:tmdb_settings/tmdb_use_credits` | On, Off | On | profile | yes |  |  | TmdbSettings, MetaDetailsViewModelLoad | C-11 Group |
| I-118 | TMDB | Productions | Switch | `profile:tmdb_settings/tmdb_use_productions` | On, Off | On | profile | yes |  |  | TmdbSettings, MetaDetailsViewModelLoad | C-11 Group |
| I-119 | TMDB | Networks | Switch | `profile:tmdb_settings/tmdb_use_networks` | On, Off | On | profile | yes |  |  | TmdbSettings, MetaDetailsViewModelLoad | C-11 Group |
| I-120 | TMDB | Episodes | Switch | `profile:tmdb_settings/tmdb_use_episodes` | On, Off | On | profile | yes |  |  | TmdbSettings, MetaDetailsViewModelLoad, HomeViewModelCwEnrichment | C-11 Group |
| I-121 | TMDB | Season Posters | Switch | `profile:tmdb_settings/tmdb_use_season_posters` | On, Off | Off | profile | yes |  |  | TmdbSettings, MetaDetailsViewModelLoad | C-11 Group |
| I-122 | TMDB | Trailers | Switch | `profile:tmdb_settings/tmdb_use_trailers` | On, Off | On | profile | yes | `AppFeaturePolicy.inAppTrailerPlaybackEnabled` |  | TrailerService, TmdbSettings, MetaDetailsViewModelLoad | C-11 Group |
| I-123 | TMDB | More Like This | Switch | `profile:tmdb_settings/tmdb_use_more_like_this` | On, Off | On | profile | yes |  |  | TmdbSettings, MetaDetailsViewModelRelated, PostPlayRecommendationController | C-11 Group |
| I-124 | TMDB | Collections | Switch | `profile:tmdb_settings/tmdb_use_collections` | On, Off | On | profile | yes |  |  | TmdbSettings, MetaDetailsViewModelRelated | C-11 Group |
| I-125 | MDBList Ratings | Enable MDBList Ratings | Switch | `profile:mdblist_settings/mdblist_enabled` | On, Off | On | profile | yes |  |  | AmbientModeViewModel | Keep |
| I-126 | MDBList Ratings | API Key | Choice | `profile:mdblist_settings/mdblist_api_key` |  |  | profile | yes |  |  | AllDebridCloudLibraryProviderApi, CloudLibraryProviderApi, CloudLibraryRepository +38 | Keep |
| I-127 | MDBList Ratings | Use Ratings on Hero | Switch | `profile:mdblist_settings/mdblist_show_on_hero` | On, Off | Off | profile | yes |  |  | MetaPreviewEnricher, MDBListSettings, FolderDetailViewModelLayout +3 | Keep |
| I-128 | Anime Skip | Enable Anime Skip | Switch | `profile:animeskip_settings/animeskip_enabled` | On, Off |  | profile | yes |  |  | AmbientModeViewModel | Keep |
| I-129 | Anime Skip | Client ID | Choice | `profile:animeskip_settings/animeskip_client_id` |  | flatMapLatest { pid -> | profile | yes |  |  | RealDebridSignIn, MdbListModule, PartyApi +18 | Keep |
| I-130 | Playback Webhooks | Webhook URL | Opens a page |  |  |  |  |  |  |  |  | Keep |
| I-131 | Playback Webhooks | Test Webhook | Button |  |  |  |  |  |  |  |  | Keep |
| I-132 | Playback Webhooks | Send Playback Events | Switch | `local_playback_webhook` | On, Off |  | device | no, this device |  |  |  | Keep |
| I-133 | Playback Webhooks | Movies | Switch | `local_playback_webhook` | On, Off |  | device | no, this device |  |  |  | C-18 Group |
| I-134 | Playback Webhooks | TV Episodes | Switch | `local_playback_webhook` | On, Off |  | device | no, this device |  |  |  | C-18 Group |
| I-135 | Playback Webhooks | Live TV | Switch | `local_playback_webhook` | On, Off |  | device | no, this device |  |  |  | C-18 Group |
| I-136 | Playback Webhooks | Chapter Changes | Switch | `local_playback_webhook` | On, Off |  | device | no, this device |  |  |  | C-18 Group |
| I-137 | Playback Webhooks | Start of Credits | Switch | `local_playback_webhook` | On, Off |  | device | no, this device |  |  |  | C-18 Group |
| I-138 | Playback Webhooks | Keep Episodes Together | Switch | `local_playback_webhook` | On, Off |  | device | no, this device |  |  |  | Keep |
| I-139 | MDBList Ratings | IMDb | Switch | `profile:mdblist_settings/mdblist_show_imdb` | On, Off |  | profile | yes |  |  | MDBListRepository, MDBListSettings, HeroCarousel | Keep |
| I-140 | MDBList Ratings | TMDB | Switch | `profile:mdblist_settings/mdblist_show_tmdb` | On, Off |  | profile | yes |  |  | MDBListRepository, MDBListSettings | Keep |
| I-141 | MDBList Ratings | Trakt | Switch | `profile:mdblist_settings/mdblist_show_trakt` | On, Off |  | profile | yes |  |  | MDBListRepository, MDBListSettings | Keep |
| I-142 | MDBList Ratings | Rotten Tomatoes | Switch | `profile:mdblist_settings/mdblist_show_tomatoes` | On, Off |  | profile | yes |  |  | MDBListRepository, MDBListSettings | Keep |
| I-143 | MDBList Ratings | Audience | Switch | `profile:mdblist_settings/mdblist_show_audience` | On, Off |  | profile | yes |  |  | MDBListRepository, MDBListSettings | Keep |
| I-144 | MDBList Ratings | Metacritic | Switch | `profile:mdblist_settings/mdblist_show_metacritic` | On, Off |  | profile | yes |  |  | MDBListRepository, MDBListSettings | Keep |
| I-145 | MDBList Ratings | Letterboxd | Switch | `profile:mdblist_settings/mdblist_show_letterboxd` | On, Off |  | profile | yes |  |  | MDBListRepository, MDBListSettings | Keep |
| I-146 | MDBList Ratings | MyAnimeList | Switch | `profile:mdblist_settings/mdblist_show_mal` | On, Off |  | profile | yes |  |  | MDBListRepository, MDBListSettings | Keep |
| I-147 | MDBList Ratings | Order of the Ratings | Choice | `profile:mdblist_settings/mdblist_rating_order` | order |  | profile | yes |  |  | MetaPreviewEnricher, MDBListSettings, MobileDetailHero +3 | Keep |

## Playback

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| PB-001 | Set Up for This Device | Apply All Suggestions | Button |  |  |  |  |  |  |  |  | Keep |
| PB-002 | Set Up for This Device | Undo | Button |  |  |  |  |  | `canUndo` |  |  | Keep |
| PB-003 | Set Up for This Device | Now: … → Suggested: … | Button |  |  |  |  |  |  |  |  | Keep |
| PB-004 | Set Up for This Device | Check Again | Button |  |  |  |  |  |  |  |  | Keep |
| PB-005 | Player | Default Player | Choice | `profile:player_settings/player_preference` | INTERNAL, EXTERNAL, ASK_EVERY_TIME | INTERNAL | profile | yes, performance: off until chosen |  |  | SoundSupport, SourceWarmUp, LibraryViewModel +2 | Keep |
| PB-006 | Player | Internal Engine | Choice | `profile:player_settings/internal_player_engine` | EXOPLAYER, MVP_PLAYER, AUTO | EXOPLAYER | profile | yes, performance: off until chosen |  |  | SoundSupport, SourceWarmUp, PlayerWindow +9 | Keep |
| PB-007 | Player | Auto-switch Engine on Startup Error | Switch | `profile:player_settings/auto_switch_internal_player_on_error` | On, Off | Off | profile | yes |  |  | PlayerRuntimeControllerObservers | C-12 Merge |
| PB-008 | Player | Release Decoder in Background | Switch | `global:device_player/release_decoder_on_background` | On, Off | Off | device | yes, performance: off until chosen | `!usesExternalPlayer` |  | PlayerRuntimeController, PlayerRuntimeControllerInitialization, PlayerRuntimeControllerMpv +1 | Keep |
| PB-009 | Player | Forward Subtitles to External Player | Switch | `profile:player_settings/external_player_forward_subtitles` | On, Off | Off | profile | yes | `playerPreference != PlayerPreference.INTERNAL` |  | StreamScreenExternal | Keep |
| PB-010 | Player | Send Intro and Outro Timestamps | Switch | `profile:player_settings/external_player_send_skip_segments` | On, Off | Off | profile | yes | `playerPreference != PlayerPreference.INTERNAL` |  | ExternalPlaybackTracker, StreamScreenExternal | Keep |
| PB-011 | Stream Selection | Best Match | Switch | `player_settings/best_match` | On, Off | On | profile | own list |  |  |  | Keep |
| PB-012 | Stream Selection | Load Before Play | Switch | `player_settings/load_before_play` | On, Off | On | profile | own list |  |  |  | Keep |
| PB-013 | Stream Selection | Streaming Apps on Source Pages | Switch | `profile:player_settings/app_sources` | On, Off | On | profile | yes |  |  | AppSources, PlaybackAvailabilityProvider | Keep |
| PB-014 | Stream Selection | Auto Stream Selection | Choice | `profile:player_settings/stream_auto_play_mode` | MANUAL, FIRST_STREAM, REGEX_MATCH, QUALITY_RANK | DEFAULT_STREAM_AUTOPLAY_MODE | profile | yes |  |  | DirectDebridStreamPreparer, EarlyAutoPlay, LinkSweep +13 | Keep |
| PB-015 | Stream Selection | Regex Pattern | Choice | `profile:player_settings/stream_auto_play_regex` |  |  | profile | yes | `streamAutoPlayMode == StreamAutoPlayMode.REGEX_MATCH` |  | DirectDebridStreamPreparer, EarlyAutoPlay, LinkSweep +10 | Keep |
| PB-016 | Stream Selection | Switch Sources That Keep Stopping | Switch | `player_settings/switch_sources_that_stop` | On, Off | On | profile | own list |  |  |  | Keep |
| PB-017 | Stream Selection | Fallback to Next Matching Source on Failure | Switch | `profile:player_settings/stream_auto_play_fallback_on_failure` | On, Off | On | profile | yes | `streamAutoPlayMode != StreamAutoPlayMode.MANUAL` |  |  | C-12 Merge |
| PB-018 | Stream Selection | Sources to Try on Failure | Slider | `profile:player_settings/stream_auto_play_fallback_max_sources` |  | DEFAULT_SOURCE_FALLBACK_MAX_SOURCES | profile | yes | `streamAutoPlayFallbackOnFailure && !blockedByEngineSwitch and streamAutoPlayMode != StreamAutoPlayMode.MANUAL` |  | PlayerRuntimeController, PlayerRuntimeControllerNextEpisode, PlayerRuntimeControllerObservers +2 | Keep |
| PB-019 | Stream Selection | Time for a Source to Start | Slider | `profile:player_settings/stream_auto_play_fallback_startup_timeout_seconds` |  | DEFAULT_SOURCE_STARTUP_TIMEOUT_SECONDS | profile | yes | `streamAutoPlayFallbackOnFailure && !blockedByEngineSwitch and streamAutoPlayMode != StreamAutoPlayMode.MANUAL` |  |  | Keep |
| PB-020 | Stream Selection | Auto-play Source Scope | Choice | `profile:player_settings/stream_auto_play_source` |  |  | profile | yes | `streamAutoPlayMode != StreamAutoPlayMode.MANUAL` |  | DirectDebridStreamPreparer, EarlyAutoPlay, LinkSweep +9 | Keep |
| PB-021 | Stream Selection | Allowed Addons | Choice | `profile:player_settings/stream_auto_play_selected_addons` |  | emptySet() | profile | yes | `effectiveAutoPlaySource != StreamAutoPlaySource.ENABLED_PLUGINS_ONLY and streamAutoPlayMode != StreamAutoPlayMode.MANUAL` |  | DirectDebridStreamPreparer, EarlyAutoPlay, LinkSweep +9 | Keep |
| PB-022 | Stream Selection | Allowed Plugins | Choice | `profile:player_settings/stream_auto_play_selected_plugins` |  | emptySet() | profile | yes | ` AppFeaturePolicy.pluginsEnabled && effectiveAutoPlaySource != StreamAutoPlaySource.INSTALLED_ADDONS_ONLY  and streamAutoPlayMode != StreamAutoPlayMode.MANUAL` |  | DirectDebridStreamPreparer, EarlyAutoPlay, LinkSweep +9 | Keep |
| PB-023 | Stream Selection | Stream Selection Timeout | Slider | `profile:player_settings/stream_auto_play_timeout_seconds` |  | listOf(0 | profile | yes |  |  |  | Keep |
| PB-024 | Stream Selection | Preload Next Episode Sources | Switch | `profile:player_settings/preload_next_episode_sources` | On, Off | On | profile | yes, performance: off until chosen |  |  | PlayerRuntimeControllerMetadata, PlayerRuntimeControllerNextEpisode, PlayerRuntimeControllerObservers | C-19 Move to Up Next |
| PB-025 | Stream Selection | Reuse Last Link | Switch | `profile:player_settings/stream_reuse_last_link_enabled` | On, Off | On | profile | yes |  |  | StreamAutoPlayPolicy, SearchBeforePlay, PlayerRuntimeController +2 | Keep |
| PB-026 | Stream Selection | Last Link Cache Duration | Choice | `profile:player_settings/stream_reuse_last_link_cache_hours` |  | DEFAULT_REUSE_LAST_LINK_HOURS | profile | yes, performance: off until chosen | `streamReuseLastLinkEnabled` |  | SearchBeforePlay, StreamScreenViewModel | Keep |
| PB-027 | Stream Selection: Quality Rules | Quality Rules | Choice | `profile:player_settings/stream_quality_rules` |  |  | profile | yes, performance: off until chosen |  |  | DirectDebridStreamPreparer, EarlyAutoPlay, LinkSweep +11 | Keep |
| PB-028 | Stream Selection: Quality Rules | Sort Sources | Choice | `profile:player_settings/stream_list_sort` | SOURCE_ORDER, BEST_QUALITY_FIRST, LARGEST_FIRST, SMALLEST_FIRST | SOURCE_ORDER | profile | yes |  |  | PlayerSourceListView, StreamScreenViewModel | Keep |
| PB-029 | Stream Selection: Quality Rules | Low-quality Release Groups | Choice | `profile:player_settings/stream_low_quality_groups` | PUSH_DOWN, HIDE, NORMAL | PUSH_DOWN | profile | yes, performance: off until chosen | `expanded` |  | DirectDebridStreamPreparer, EarlyAutoPlay, LinkSweep +10 | Keep |
| PB-030 | Stream Selection: Quality Rules | Trusted Release Groups | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes | `expanded` |  |  | Keep |
| PB-031 | Stream Selection: Quality Rules | Size Range | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes | `expanded` |  |  | Keep |
| PB-032 | Stream Selection: Quality Rules | Reset to Recommended | Button |  |  |  |  |  | `expanded` |  |  | Keep |
| PB-033 | Stream Selection: Quality Rules | Preferred Resolutions | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-034 | Stream Selection: Quality Rules | Required Resolutions | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-035 | Stream Selection: Quality Rules | Excluded Resolutions | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-036 | Stream Selection: Quality Rules | Preferred Qualities | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-037 | Stream Selection: Quality Rules | Required Qualities | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-038 | Stream Selection: Quality Rules | Excluded Qualities | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-039 | Stream Selection: Quality Rules | Preferred Visual Tags | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-040 | Stream Selection: Quality Rules | Required Visual Tags | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-041 | Stream Selection: Quality Rules | Excluded Visual Tags | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-042 | Stream Selection: Quality Rules | Preferred Audio Tags | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-043 | Stream Selection: Quality Rules | Required Audio Tags | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-044 | Stream Selection: Quality Rules | Excluded Audio Tags | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-045 | Stream Selection: Quality Rules | Preferred Channels | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-046 | Stream Selection: Quality Rules | Required Channels | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-047 | Stream Selection: Quality Rules | Excluded Channels | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-048 | Stream Selection: Quality Rules | Preferred Encodes | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-049 | Stream Selection: Quality Rules | Required Encodes | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-050 | Stream Selection: Quality Rules | Excluded Encodes | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-051 | Stream Selection: Quality Rules | Preferred Languages | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-052 | Stream Selection: Quality Rules | Required Languages | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-053 | Stream Selection: Quality Rules | Excluded Languages | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-054 | Stream Selection: Quality Rules | Required Release Groups | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-055 | Stream Selection: Quality Rules | Excluded Release Groups | Choice | `profile:player_settings/stream_quality_rules (one value)` |  |  | profile | yes |  |  |  | C-10 Group by subject |
| PB-056 | Up Next | Auto-play Next Episode | Switch | `profile:player_settings/stream_auto_play_next_episode_enabled` | On, Off | Off | profile | yes |  |  | ExternalPlaybackAutoNext, ExternalPlaybackLaunch, PlayerRuntimeControllerNextEpisode +4 | Keep |
| PB-057 | Up Next | Fallback When Binge Group Fails | Switch | `profile:player_settings/stream_auto_play_next_episode_fallback_enabled` | On, Off | On | profile | yes | `streamAutoPlayNextEpisodeEnabled && streamAutoPlayMode == StreamAutoPlayMode.MANUAL` |  | PlayerRuntimeControllerNextEpisode, PlayerRuntimeControllerNextEpisodeReady | C-24 Rename |
| PB-058 | Up Next | Next Episode Threshold Mode | Choice | `profile:player_settings/next_episode_threshold_mode` | PERCENTAGE, MINUTES_BEFORE_END | PERCENTAGE | profile | yes |  |  | PlayerRuntimeControllerObservers | Keep |
| PB-059 | Up Next | Threshold Percentage | Slider | `profile:player_settings/next_episode_threshold_percent_v2` |  | 99f | profile | yes |  |  |  | Keep |
| PB-060 | Up Next | Threshold Minutes | Slider | `profile:player_settings/next_episode_threshold_minutes_before_end_v2` |  | 2f | profile | yes |  |  |  | Keep |
| PB-061 | Up Next | Are You Still Watching? | Switch | `profile:player_settings/still_watching_enabled` | On, Off | Off | profile | yes | `streamAutoPlayNextEpisodeEnabled` |  | DiscoverMixViewModel, PlayerRuntimeControllerMetadata, PlayerRuntimeControllerObservers +1 | Keep |
| PB-062 | Up Next | Episode Threshold | Slider | `profile:player_settings/still_watching_episode_threshold` |  | DEFAULT_STILL_WATCHING_EPISODE_THRESHOLD | profile | yes | `stillWatchingEnabled and streamAutoPlayNextEpisodeEnabled` |  | DiscoverMixViewModel, PlayerRuntimeControllerObservers | Keep |
| PB-063 | Up Next | Prefer Binge Group (Next Episode) | Switch | `profile:player_settings/stream_auto_play_prefer_bingegroup_next_episode` | On, Off | On | profile | yes |  |  |  | C-24 Rename |
| PB-064 | Up Next | Reuse Binge Group | Switch | `profile:player_settings/stream_auto_play_reuse_binge_group` | On, Off | Off | profile | yes | `streamAutoPlayPreferBingeGroupForNextEpisode` |  |  | C-24 Rename |
| PB-065 | Up Next | Post-play Recommendations | Switch | `profile:player_settings/post_play_recommendations_enabled` | On, Off | On | profile | yes |  |  | PostPlayRecommendationController | Keep |
| PB-066 | Up Next | Movie Recommendation Timing | Slider | `profile:player_settings/post_play_movie_threshold_percent` |  | DEFAULT_POST_PLAY_MOVIE_THRESHOLD_PERCENT | profile | yes | `postPlayRecommendationsEnabled` |  | PostPlayRecommendationController | Keep |
| PB-067 | Up Next | Playback Order | Switch | `player_settings/playback_orders` | On, Off | On | profile | own list |  |  |  | Keep |
| PB-068 | Skip Segments | Skip Intro | Switch | `profile:player_settings/skip_intro_enabled` | On, Off | On | profile | yes |  |  | PlayerRuntimeController, PlayerRuntimeControllerChapters, PlayerRuntimeControllerObservers +1 | Keep |
| PB-069 | Skip Segments | Recognize Openings by Sound | Switch | `profile:player_settings/recognize_openings_enabled` | On, Off | Off | profile | yes |  |  | OpeningSound | Keep |
| PB-070 | Skip Segments | Share Found Openings | Switch | `profile:player_settings/share_openings_enabled` | On, Off | Off | profile | yes |  |  | OpeningSound | Keep |
| PB-071 | Skip Segments | Intro / Opening | Switch | `profile:player_settings/auto_skip_segment_types` | On, Off |  | profile | yes |  |  | YtMusicRepository, SyllableRuns, TtmlLyrics +767 | Keep |
| PB-072 | Skip Segments | Recap | Switch | `profile:player_settings/auto_skip_segment_types` | On, Off |  | profile | yes |  |  | YtMusicRepository, SyllableRuns, TtmlLyrics +767 | Keep |
| PB-073 | Skip Segments | Outro / Ending | Switch | `profile:player_settings/auto_skip_segment_types` | On, Off |  | profile | yes |  |  | YtMusicRepository, SyllableRuns, TtmlLyrics +767 | Keep |
| PB-074 | Skip Segments | End Credits | Switch | `profile:player_settings/auto_skip_segment_types` | On, Off |  | profile | yes |  |  | YtMusicRepository, SyllableRuns, TtmlLyrics +767 | Keep |
| PB-075 | Player Interface | Content Warnings | Switch | `profile:player_settings/parental_guide_enabled` | On, Off | On | profile | yes |  |  | PlayerRuntimeController, PlayerRuntimeControllerMetadata, PlayerRuntimeControllerObservers | Keep |
| PB-076 | Player Interface | Show Chapters | Switch | `profile:player_settings/exo_chapters_enabled` | On, Off | Off | profile | yes |  |  | PlayerRuntimeControllerChapters, PlayerRuntimeControllerObservers | Keep |
| PB-077 | Player Interface | Show Chapter Title | Switch | `profile:player_settings/chapter_title_enabled` | On, Off | On | profile | yes |  |  | PlayerRuntimeControllerObservers | Keep |
| PB-078 | Seek Thumbnails | Seek Thumbnails | Switch | `shared:seek_thumbnails/enabled` | On, Off | On | device | yes, performance: off until chosen |  |  | AuthManager, LauncherVolumeKeys, NavigationSounds +21 | Keep |
| PB-079 | Seek Thumbnails | Include 4K and HDR | Switch | `shared:seek_thumbnails/include_4k` | On, Off | Off | device | yes, performance: off until chosen |  |  | AuthManager, ActiveProfile, SiloProvider +8 | Keep |
| PB-080 | Seek Thumbnails | When to Make Thumbnails | Choice | `shared:seek_thumbnails/when` | SEEKING, WATCHING, RIGHT_AWAY | SEEKING | device | yes, performance: off until chosen |  |  | AuthManager, ActiveProfile, SiloProvider +10 | Keep |
| PB-081 | Seek Thumbnails | Storage Limit | Choice | `shared:seek_thumbnails/storage_mb` |  | 50 | device | yes, performance: off until chosen |  |  | AuthManager, ActiveProfile, SiloProvider +8 | Keep |
| PB-082 | Seek Thumbnails | Clear Saved Thumbnails | Button |  |  |  |  |  |  |  |  | Keep |
| PB-083 | Seek Thumbnails | Seekr API Key | Choice | `seek_thumbnails (Seekr key)` |  |  | device | no |  |  |  | Keep |
| PB-084 | Audio | Preferred Audio Language | Choice | `profile:player_settings/preferred_audio_language` |  | DEVICE | profile | yes |  |  | UsenetSources, ListChannelLinks, PlayerRuntimeControllerInitialization +3 | Keep |
| PB-085 | Audio | Secondary Preferred Language | Choice | `profile:player_settings/secondary_preferred_audio_language` |  | null | profile | yes |  |  | ListChannelLinks, PlayerRuntimeControllerInitialization, PlayerRuntimeControllerMetadata +2 | Keep |
| PB-086 | Audio | Skip Silence | Switch | `profile:player_settings/skip_silence` | On, Off | Off | profile | yes, performance: off until chosen | `isExoEngine` |  | MusicPlayer, MusicSettings, PlayerRuntimeControllerInitialization | Keep |
| PB-087 | Audio | Night Mode | Choice | `profile:player_settings/night_mode` | OFF, LIGHT, MEDIUM, STRONG | OFF | profile | yes, performance: off until chosen | `isExoEngine` |  | AudioSelectionOverlay, PlayerRuntimeControllerAudioDelay, PlayerRuntimeControllerInitialization +3 | Keep |
| PB-088 | Audio | Remember Audio Delay per Device | Switch | `profile:player_settings/remember_audio_delay_per_device` | On, Off | On | profile | yes |  |  | PlayerRuntimeControllerInitialization, PlayerRuntimeControllerObservers | Keep |
| PB-089 | Audio | Decoder Priority | Choice | `profile:player_settings/decoder_priority` |  | 1 | profile | yes, performance: off until chosen |  |  | AudioTranscodingPolicy, SoundSupport, PlayerRuntimeControllerAudioDelay +1 | Keep |
| PB-090 | Audio | Enable Downmix | Switch | `profile:player_settings/downmix_enabled` | On, Off |  | profile | yes, performance: off until chosen |  |  |  | Keep |
| PB-091 | Audio | Number of Channels | Choice | `profile:player_settings/audio_output_channels` | CHANNELS_2_0, CHANNELS_2_1, CHANNELS_3_0, CHANNELS_3_1, CHANNELS_4_0, CHANNELS_4_1, CHANNELS_5_0, CHANNELS_5_1, CHANNELS_7_0 | default | profile | yes, performance: off until chosen | `effectiveDownmixEnabled` |  |  | Keep |
| PB-092 | Audio | Maintain Original Audio on Downmix | Switch | `profile:player_settings/maintain_original_audio_on_downmix` | On, Off | On | profile | yes, performance: off until chosen | `effectiveDownmixEnabled` |  |  | Keep |
| PB-093 | Audio | LFE Level on Downmix | Choice | `profile:player_settings/downmix_lfe_level` | OFF, HALF, FULL | OFF | profile | yes, performance: off until chosen | `effectiveDownmixEnabled` |  | PlayerRuntimeControllerAudioDelayRoutes, PlayerRuntimeControllerInitialization, PlayerRuntimeControllerRenderers | Keep |
| PB-094 | Audio | Tunneled Playback | Switch | `profile:player_settings/tunneling_enabled` | On, Off | Off | profile | yes, performance: off until chosen |  |  | TvSetup, PlayerWindow, PhonePicture +10 | Keep |
| PB-095 | Audio | Audio Transcoding | Choice | `profile:player_settings/audio_transcoding_mode` |  |  | profile | yes, performance: off until chosen |  |  |  | Keep |
| PB-096 | Audio | Limit E-AC-3 Output to 5.1 | Switch | `profile:player_settings/limit_eac3_to_five_one` | On, Off | Off | profile | yes, performance: off until chosen | `effectiveTranscodingMode == AudioTranscodingMode.EAC3 and effectiveTranscodingMode != AudioTranscodingMode.OFF` |  | AudioTranscodingPolicy, Eac3TranscodingSupport, PlayerRuntimeControllerErrorRecovery | Keep |
| PB-097 | Subtitles | Preferred Language | Choice | `profile:player_settings/subtitle_preferred_language` |  |  | profile | yes |  |  | UsenetSources | Keep |
| PB-098 | Subtitles | Secondary Preferred Language | Choice | `profile:player_settings/subtitle_secondary_language` |  | null | profile | yes |  |  | TrailerPlayerPool, PlayerFilmForPhone, PlayerRuntimeControllerInitialization +7 | Keep |
| PB-099 | Subtitles | Use Forced Subtitles | Switch | `profile:player_settings/subtitle_use_forced_subtitles` | On, Off | On | profile | yes |  |  | PlayerRuntimeControllerInitialization, PlayerRuntimeControllerObservers, PlayerRuntimeControllerSubtitleAutoSelect +1 | Keep |
| PB-100 | Subtitles | Show Only Preferred Languages | Switch | `profile:player_settings/subtitle_show_only_preferred_languages` | On, Off | Off | profile | yes |  |  | SubtitleSelectionItems, SubtitleSelectionOverlay | Keep |
| PB-101 | Subtitles | Strip SDH Subtitles | Switch | `profile:player_settings/subtitle_strip_sdh` | On, Off | On | profile | yes |  |  | TrailerPlayerPool, NuvioMpvSurfaceView, PlayerRuntimeControllerInitialization +2 | Keep |
| PB-102 | Subtitles | Use libass for ASS/SSA Subtitles | Switch | `profile:player_settings/use_libass` | On, Off | On | profile | yes, performance: off until chosen |  |  | PlayerRuntimeControllerInitialization, PlayerRuntimeControllerStartupTracks, PlayerScreen +5 | Keep |
| PB-103 | Subtitles | ASS Render Mode | Choice | `profile:player_settings/libass_render_mode` |  | DEFAULT | profile | yes, performance: off until chosen | `useLibass` |  | PlayerRuntimeControllerInitialization, PlayerRuntimeControllerTracks, PlayerScreen +3 | Keep |
| PB-104 | Subtitles | Subtitle Render Resolution | Choice | `profile:player_settings/libass_render_scale` | FULL, THREE_QUARTER, HALF, THIRD, QUARTER | FULL | profile | yes, performance: off until chosen | `useLibass` |  | PlayerRuntimeControllerInitialization | Keep |
| PB-105 | Subtitles: Second Subtitles | Show Automatically | Choice | `second subtitle style` |  | null | profile | yes |  |  |  | Keep |
| PB-106 | Subtitles: Second Subtitles | Size | Slider | `second subtitle style` |  | 100 | profile | yes |  |  |  | Keep |
| PB-107 | Subtitles: Second Subtitles | Color | Choice | `second subtitle style` |  | toArgb() | profile | yes |  |  |  | Keep |
| PB-108 | Subtitles: Second Subtitles | Position | Choice | `second subtitle style` |  | center_end | profile | yes |  |  |  | Keep |
| PB-109 | Subtitles | Auto Sync Subtitles | Switch | `shared:nuvio_tv_autosync/automatic_subtitle_sync_enabled` | On, Off |  | device | yes, performance: off until chosen |  |  | LauncherVolumeKeys, MusicListenBrainz, MusicScrobbler +1 | Keep |
| PB-110 | Subtitles | Auto Sync Tolerance | Slider | `shared:nuvio_tv_autosync/automatic_subtitle_sync_tolerance_ms` |  |  | device | yes, performance: off until chosen | `checked` |  |  | Keep |
| PB-111 | Subtitles | Sync Subtitles to Audio | Switch | `shared:nuvio_audio_sync_settings/audio_sync_fallback_enabled` | On, Off |  | device | yes, performance: off until chosen |  |  |  | Keep |
| PB-112 | Subtitles | English Speech Model (… MB) | Choice | `speech model on this device` |  |  | device | no, this device | `autoSyncOn && fallbackOn` |  |  | Keep |
| PB-113 | Subtitles | Audio Sampling | Choice | `shared:nuvio_audio_sync_settings/audio_sync_sampling_mode` |  |  | device | yes, performance: off until chosen | `autoSyncOn && fallbackOn` |  |  | Keep |
| PB-114 | Video | Remember Zoom for Each Show | Switch | `player_settings/remember_video_zoom` | On, Off | On | profile | own list |  |  |  | Keep |
| PB-115 | Video | Frame Rate Matching | Choice | `profile:player_settings/frame_rate_matching_mode` | OFF, START, START_STOP | OFF | profile | yes, performance: off until chosen | `!phone` |  | TvSetup, PhonePicture, PlayerRuntimeControllerAfrPreflight +5 | C-22 Rename |
| PB-116 | Video | Resolution Matching | Switch | `profile:player_settings/resolution_matching_enabled` | On, Off | Off | profile | yes, performance: off until chosen | `!phone` |  | FrameRateDisplay, TvSetup, PhonePicture +3 | C-22 Rename |
| PB-117 | Video | Dolby Vision Handling | Choice | `profile:player_settings/dv7_handling_mode` | AUTO, HDR10_BASE_LAYER, DV81_LIBDOVI, STRIP_DV, OFF | AUTO | profile | yes, performance: off until chosen | `usesExoPlayerEngine` |  |  | C-23 Move to Expert Video |
| PB-118 | Video | Preserve DV Mapping (DV7 to DV8.1) | Switch | `profile:player_settings/experimental_dv7_to_dv81_preserve_mapping_enabled` | On, Off | Off | profile | yes, performance: off until chosen | `usesExoPlayerEngine` |  | PlayerRuntimeControllerInitialization | C-23 Move to Expert Video |
| PB-119 | Video | Convert DV5 to DV8.1 | Switch | `profile:player_settings/experimental_dv5_to_dv81_enabled` | On, Off | Off | profile | yes, performance: off until chosen | `usesExoPlayerEngine` |  | PlayerRuntimeControllerInitialization | C-23 Move to Expert Video |
| PB-120 | Video | Ignore Dolby Vision Letterbox Metadata (L5) | Switch | `global:device_player/zero_dovi_level5` | On, Off | Off | device | yes, performance: off until chosen | `usesExoPlayerEngine` |  | DolbyVisionExtractorsFactory, DolbyVisionMatroskaTransformer, DoviBridge +1 | C-23 Move to Expert Video |
| PB-121 | Video | Strip HDR10+ Metadata | Switch | `profile:player_settings/strip_hdr10plus_sei` | On, Off | Off | profile | yes, performance: off until chosen | `usesExoPlayerEngine` |  | DolbyVisionExtractorsFactory, DolbyVisionMatroskaTransformer, TvSetup +1 | C-23 Move to Expert Video |
| PB-122 | Video | True Black Bars | Switch | `global:device_player/transparent_letterbox` | On, Off | Off | device | yes | `usesExoPlayerEngine` |  | PlayerRuntimeControllerObservers, PlayerScreen, PlayerUiState | C-23 Move to Expert Video |
| PB-123 | Video | Hardware Decoding (MPV-only) | Choice | `profile:player_settings/mpv_hardware_decode_mode` | LEGACY_DIRECT_COPY, AUTO_SAFE, HARDWARE_COPY, HARDWARE_DIRECT, DISABLED | HARDWARE_DIRECT | profile | yes, performance: off until chosen | `usesMpvEngine` |  | PlayerRuntimeControllerInitialization, PlayerRuntimeControllerObservers | C-23 Move to Expert Video |
| PB-124 | Video | Hi10P G-NEXT SW Fallback (MPV-only) | Switch | `profile:player_settings/mpv_hi10p_gnext_software_fallback_enabled` | On, Off | Off | profile | yes | `usesMpvEngine` |  |  | C-23 Move to Expert Video |
| PB-125 | Buffer & Network | ExoPlayer Native Memory | Switch | `profile:player_settings/nuvio_performance_mode_enabled` | On, Off |  | profile | yes |  |  | SevenBandEqualizerSettings, CloudLibraryModels, CloudLibraryRepository +31 | Keep |
| PB-126 | Buffer & Network | Custom Playback Buffers | Switch | `profile:player_settings/buffer_engine_enabled` | On, Off | Off | profile | yes, performance: off until chosen |  |  | TrailerPlayerPool, LastPlaybackDiagnostics, NuvioExoPlayerPerformanceHelper +3 | Keep |
| PB-127 | Buffer & Network | Adaptive Buffer Limit (Experimental) | Switch | `profile:player_settings/adaptive_vod_buffer_enabled` | On, Off | Off | profile | yes, performance: off until chosen |  |  | PlayerRuntimeControllerInitialization | Keep |
| PB-128 | Buffer & Network | Custom Network | Switch | `profile:player_settings/parallel_network_enabled` | On, Off | Off | profile | yes, performance: off until chosen |  |  | LastPlaybackDiagnostics, NuvioExoPlayerPerformanceHelper, PlayerRuntimeControllerInitialization | C-24 Rename |
| PB-129 | Buffer & Network | Min Buffer Duration | Slider | `profile:player_settings/min_buffer_ms` |  | DEFAULT_MIN_BUFFER_MS | profile | yes, performance: off until chosen |  |  | BitrateAwareLoadControl, NuvioExoPlayerPerformanceHelper, PlayerMediaSourceFactory +1 | Keep |
| PB-130 | Buffer & Network | Max Buffer Duration | Slider | `profile:player_settings/max_buffer_ms` |  | DEFAULT_MAX_BUFFER_MS | profile | yes, performance: off until chosen |  |  | BitrateAwareLoadControl, NuvioExoPlayerPerformanceHelper, PlayerMediaSourceFactory +1 | Keep |
| PB-131 | Buffer & Network | Initial Buffer | Slider | `profile:player_settings/buffer_for_playback_ms` |  | DEFAULT_BUFFER_FOR_PLAYBACK_MS | profile | yes, performance: off until chosen |  |  | BitrateAwareLoadControl, NuvioExoPlayerPerformanceHelper, PlayerRuntimeControllerInitialization | Keep |
| PB-132 | Buffer & Network | Buffer After Rebuffer | Slider | `profile:player_settings/buffer_for_playback_after_rebuffer_ms` |  | DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS | profile | yes, performance: off until chosen |  |  | BitrateAwareLoadControl, NuvioExoPlayerPerformanceHelper, PlayerRuntimeControllerInitialization | Keep |
| PB-133 | Buffer & Network | Back Buffer Duration | Slider | `profile:player_settings/back_buffer_duration_ms` |  | DEFAULT_BACK_BUFFER_DURATION_MS | profile | yes, performance: off until chosen |  |  | BitrateAwareLoadControl, NuvioExoPlayerPerformanceHelper, PlayerRuntimeControllerInitialization | Keep |
| PB-134 | Buffer & Network | Managed Memory Budget | Switch | `profile:player_settings/buffer_budget_managed` | On, Off |  | profile | yes, performance: off until chosen |  |  | TrailerPlayerPool, TvSetup, NuvioExoPlayerPerformanceHelper +3 | Keep |
| PB-135 | Buffer & Network | Target Buffer Size | Slider | `profile:player_settings/target_buffer_size_mb` |  | flatMapLatest { pid -> | profile | yes, performance: off until chosen |  |  | TrailerPlayerPool, EpisodeOptionsOverlay, NuvioExoPlayerPerformanceHelper +3 | Keep |
| PB-136 | Buffer & Network | Allow Larger Target Buffer | Switch | `profile:player_settings/allow_large_target_buffer` | On, Off |  | profile | yes, performance: off until chosen |  |  | TvSetup, NuvioExoPlayerPerformanceHelper, PlayerRuntimeControllerInitialization | Keep |
| PB-137 | Buffer & Network | VOD Disk Cache | Switch | `profile:player_settings/vod_cache_enabled` | On, Off |  | profile | yes, performance: off until chosen |  |  | PlayerMediaSourceFactory, PlayerRuntimeControllerInitialization | C-24 Rename |
| PB-138 | Buffer & Network | Auto Size | Switch | `profile:player_settings/vod_cache_size_mode` | On, Off |  | profile | yes, performance: off until chosen |  |  | PlayerMediaSourceFactory, PlayerRuntimeControllerInitialization, PlayerRuntimeControllerObservers | Keep |
| PB-139 | Buffer & Network | VOD Cache Size | Slider | `profile:player_settings/vod_cache_size_mb` |  | DEFAULT_VOD_CACHE_SIZE_MB | profile | yes, performance: off until chosen | `!autoMode` |  | PlayerMediaSourceFactory, PlayerRuntimeControllerInitialization, PlayerRuntimeControllerObservers | Keep |
| PB-140 | Buffer & Network | Parallel Connections | Switch | `profile:player_settings/use_parallel_connections` | On, Off |  | profile | yes, performance: off until chosen |  |  | NuvioExoPlayerPerformanceHelper, PlayerMediaSourceFactory, PlayerRuntimeControllerInitialization | Keep |
| PB-141 | Buffer & Network | Connection Count | Slider | `profile:player_settings/parallel_connection_count` |  | DEFAULT_PARALLEL_CONNECTION_COUNT | profile | yes, performance: off until chosen | `useParallelConnections` |  | LiveTvRepositoryProviders, PlaylistConnectionUsage | Keep |
| PB-142 | Buffer & Network | Chunk Size | Slider | `profile:player_settings/parallel_chunk_size_kb` |  |  | profile | yes, performance: off until chosen | `useParallelConnections` |  |  | Keep |
| PB-143 | P2P Streaming | Enable P2P | Switch | `global:torrent/p2p_enabled` | On, Off | Off | device | yes, performance: off until chosen |  |  | TorrentSettings, ListChannelLinks, StreamScreen +1 | Keep |
| PB-144 | P2P Streaming | Hide Torrent Stats | Switch | `global:torrent/hide_torrent_stats` | On, Off | On | device | yes, performance: off until chosen |  |  | TorrentSettings, PlayerRuntimeController, PlayerRuntimeControllerPlaybackEvents +4 | Keep |
| PB-145 | P2P Streaming | Torrent Profile | Choice | `global:torrent/torrent_profile` | SOFT, BALANCED, FAST | BALANCED | device | yes, performance: off until chosen |  |  | TorrentEngineConfig, TorrentService, TorrentSettings | Keep |
| PB-146 | P2P Streaming | Torrent Cache Size | Choice | `global:torrent/cache_size` | MEMORY_ONLY, NONE, GB_2, GB_5, GB_10 | GB_2 | device | yes, performance: off until chosen |  |  | TorrentEngineConfig, TorrentService, TorrentSettings +4 | Keep |
| PB-147 | P2P Streaming | Clear Torrent Cache | Button |  |  |  |  |  |  |  |  | Keep |
| PB-148 | Downloads | Show Download Buttons | Switch | `profile:player_settings/show_download_buttons` | On, Off | On | profile | yes |  |  | MetaDetailsScreen, MetaDetailsViewModel, HomeScreen +1 | Keep |
| PB-149 | Downloads | Google Drive | Opens a page |  |  |  |  |  | `access != null` |  |  | Keep |
| PB-150 | Downloads | Movies & TV | Choice | `download places, per profile` |  |  | device | no, this device |  |  |  | Keep |
| PB-151 | Downloads | nuTube Videos | Choice | `download places, per profile` |  |  | device | no, this device |  |  |  | Keep |
| PB-152 | Downloads | Music | Choice | `download places, per profile` |  |  | device | no, this device |  |  |  | Keep |
| PB-153 | Downloads | nuTube Video Quality | Choice | `download places, per profile` |  |  | device | no, this device |  |  |  | Keep |
| PB-154 | Downloads | Song Quality | Choice | `download places, per profile` |  |  | device | no, this device | `session != null` |  |  | Keep |
| PB-155 | Picture-in-Picture | Picture-in-Picture Size | Choice | `launcher_pip` |  |  | device | yes |  |  |  | Keep |
| PB-156 | Picture-in-Picture (phone) | Picture-in-Picture | Opens a page |  |  |  |  |  |  |  |  | Keep |

## Playback (Essential)

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| PE-001 |  | Stream Selection | Choice | `profile:player_settings/stream_auto_play_mode` | MANUAL, FIRST_STREAM, REGEX_MATCH, QUALITY_RANK | DEFAULT_STREAM_AUTOPLAY_MODE | profile | yes |  |  | DirectDebridStreamPreparer, EarlyAutoPlay, LinkSweep +13 | C-25 Same names as Advanced |
| PE-002 |  | Auto-play Next Episode | Switch | `profile:player_settings/stream_auto_play_next_episode_enabled` | On, Off | Off | profile | yes |  |  | ExternalPlaybackAutoNext, ExternalPlaybackLaunch, PlayerRuntimeControllerNextEpisode +4 | Keep |
| PE-003 |  | Post-play Recommendations | Switch | `profile:player_settings/post_play_recommendations_enabled` | On, Off | On | profile | yes |  |  | PostPlayRecommendationController | Keep |
| PE-004 |  | P2P Streams | Switch | `global:torrent/p2p_enabled` | On, Off | Off | device | yes, performance: off until chosen |  |  | TorrentSettings, ListChannelLinks, StreamScreen +1 | C-25 Same names as Advanced |
| PE-005 |  | Subtitle Language | Choice | `profile:player_settings/subtitle_preferred_language` |  | SubtitleStyleSettings() | profile | yes |  |  | UsenetSources | C-25 Same names as Advanced |
| PE-006 |  | Use Forced Subtitles | Switch | `profile:player_settings/subtitle_use_forced_subtitles` | On, Off | On | profile | yes |  |  | PlayerRuntimeControllerInitialization, PlayerRuntimeControllerObservers, PlayerRuntimeControllerSubtitleAutoSelect +1 | Keep |
| PE-007 |  | Audio Language | Choice | `profile:player_settings/preferred_audio_language` |  | DEVICE | profile | yes |  |  | UsenetSources, ListChannelLinks, PlayerRuntimeControllerInitialization +3 | C-25 Same names as Advanced |
| PE-008 |  | Decoder Priority | Choice | `profile:player_settings/decoder_priority` |  | 1 | profile | yes, performance: off until chosen |  |  | AudioTranscodingPolicy, SoundSupport, PlayerRuntimeControllerAudioDelay +1 | Keep |

## Discover

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| DIS-001 |  | Your Taste | Opens a page |  |  |  |  |  | `on) item(key = "start"` |  |  | Keep |
| DIS-002 |  | Pick Five You Love | Opens a page |  |  |  |  |  | `on) item(key = "start"` |  |  | Keep |
| DIS-003 |  | Your Taste in Words | Opens a page |  |  |  |  |  | `askHasKey and on) item(key = "start"` |  |  | Keep |
| DIS-004 |  | Show My Country in Discover | Switch | `discover store` | On, Off |  | profile | yes | `on) item(key = "start"` |  |  | Keep |
| DIS-005 |  | Picked for You | Switch | `discover store` | On, Off |  | profile | yes | `on) item(key = "home"` |  |  | Keep |
| DIS-006 |  | Rows by Genre | Switch | `discover store` | On, Off |  | profile | yes | `on) item(key = "home"` |  |  | Keep |
| DIS-007 |  | Because You Watched… | Switch | `discover store` | On, Off |  | profile | yes | `on) item(key = "home"` |  |  | Keep |
| DIS-008 |  | Hidden Gems | Switch | `discover store` | On, Off |  | profile | yes | `on) item(key = "home"` |  |  | Keep |
| DIS-009 |  | Discover Tiles | Switch | `discover store` | On, Off |  | profile | yes | `on) item(key = "home"` |  |  | Keep |
| DIS-010 |  | Channels | Switch | `discover store` | On, Off |  | profile | yes | `on) item(key = "home"` |  |  | Keep |
| DIS-011 |  | Leave Out | Choice | `discover store` |  | emptyList() | profile | yes | `on) item(key = "tune"` |  |  | Keep |
| DIS-012 |  | Leave Out Languages | Choice | `discover store` |  |  | profile | yes | `on) item(key = "tune"` |  |  | Keep |
| DIS-013 |  | Open Ask | Button |  |  |  |  |  | `on) item(key = "question"` |  |  | Keep |
| DIS-014 |  | Rate Titles | Switch | `discover store` | On, Off |  | profile | yes |  |  |  | Keep |
| DIS-015 |  | Ask How It Was After a Film | Switch | `discover store` | On, Off |  | profile | yes |  |  |  | Keep |
| DIS-016 |  | Send My Ratings to Trackers | Switch | `discover store` | On, Off |  | profile | yes |  |  |  | Keep |
| DIS-017 |  | Use My Tracker Ratings | Switch | `discover store` | On, Off |  | profile | yes |  |  |  | Keep |
| DIS-018 |  | Your Thumbs | Button |  |  |  |  |  |  |  |  | Keep |
| DIS-019 | Your key | AI Daily Limit | Choice | `discover store` |  |  | profile | yes |  |  |  | Keep |

## Live TV

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| LT-001 | Setup: Playlists & Guides | Live TV Is Turned Off | Button |  |  |  |  |  | `!showInSidebar` |  |  | Keep |
| LT-002 | Setup: Playlists & Guides | Sync & Backups | Button |  |  |  |  |  |  |  |  | Keep |
| LT-003 | Setup: Playlists & Guides | Add From Your Phone | Button |  |  |  |  |  |  |  |  | Keep |
| LT-004 | Setup: Playlists & Guides | (Stalker) | Button |  |  |  |  |  |  |  |  | Keep |
| LT-005 | Setup: Playlists & Guides | Add M3U Playlist | Button |  |  |  |  |  |  |  |  | Keep |
| LT-006 | Setup: Playlists & Guides | Add Xtream Codes Login | Button |  |  |  |  |  |  |  |  | Keep |
| LT-007 | Setup: Playlists & Guides | Add Stalker / Ministra Portal | Button |  |  |  |  |  |  |  |  | Keep |
| LT-008 | Setup: Playlists & Guides | Add Channels from an Add-on | Button |  |  |  |  |  |  |  |  | Keep |
| LT-009 | Setup: Playlists & Guides | On | Button |  |  |  |  |  |  |  |  | Keep |
| LT-010 | Setup: Playlists & Guides | Add EPG Source | Button |  |  |  |  |  |  |  |  | Keep |
| LT-011 | Setup: Playlists & Guides | Update Everything Now | Button |  |  |  |  |  |  |  |  | Keep |
| LT-012 | Setup: Playlists & Guides | Check Playlists for Updates Every | Choice | `live/playlist_refresh_hours` |  | 24 | profile | yes |  |  | LiveTvRepositoryRefresh | Keep |
| LT-013 | Setup: Playlists & Guides | Check Guides for Updates Every | Choice | `live/epg_refresh_hours` |  | 12 | profile | yes |  |  | LiveTvRepositoryRefresh | Keep |
| LT-014 | Setup: Playlists & Guides | Show Update Banners | Switch | `live/show_import_progress` | On, Off | On | profile | yes |  |  | LiveTvGuideScreen, LiveTvLoadingHost | Keep |
| LT-015 | Setup: Playlists & Guides | DNS | Choice | `shared:livetv_dns/choice` |  |  | device | yes |  |  | ForkDns | C-09 Move to Advanced |
| LT-016 | Setup: Playlists & Guides | Playlists on This Profile | Choice | `live/hidden_playlists` |  |  | profile | yes |  |  | LiveTvPrivatePlaylists, HomeRowChannels, OnDemandRepository +13 | Keep |
| LT-017 | Setup: Channels | Channel Name Cleanup | Choice | `live/name_removals` |  |  | profile | yes |  |  | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +401 | Keep |
| LT-018 | Setup: Channels | Automatic Channel Name Cleanup | Switch | `live/name_removals` | On, Off | Off | profile | yes |  |  | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +401 | C-17 Group |
| LT-019 | Setup: Channels | Also Clean Group Names | Switch | `live/clean_group_names` | On, Off | Off | profile | yes |  |  | ChannelDisplayChanges, LiveTvChannelStore | C-17 Group |
| LT-020 | Setup: Channels | Clean On Demand Group Names | Switch | `live/clean_vod_group_names` | On, Off | Off | profile | yes |  |  | VodGroupNames | C-17 Group |
| LT-021 | Setup: Channels | Add Common Prefixes & Suffixes | Button |  |  |  |  |  | `nameRemovals.isBlank()` |  |  | Keep |
| LT-022 | Setup: Channels | Hide Stray Entries | Switch | `live/hide_stray_entries` | On, Off | On | profile | yes |  |  | LiveTvRepository, LiveTvRepositoryChannels, LiveTvSettingsViewModel | Keep |
| LT-023 | Setup: Channels | Hidden Channels | Choice | `live/hidden_channels` |  | null | profile | yes |  |  | CloudflareKiller, Innertube, CamerasPanel +123 | Keep |
| LT-024 | Setup: Channels | Hidden Groups | Choice | `live/hidden_groups` |  | null | profile | yes |  |  | CloudflareKiller, Innertube, CamerasPanel +118 | Keep |
| LT-025 | Setup: Channels | My Groups | Choice | `live/custom_groups` |  |  | profile | yes |  |  | AppsRowBackdropStore, SevenBandEqualizerSettings, UsenetRankingWebPage +16 | Keep |
| LT-026 | Setup: Channels | List Channels | Opens a page |  |  |  |  |  |  |  |  | Keep |
| LT-027 | Setup: Channels | Clear Favorites | Button |  |  |  |  |  |  |  |  | Keep |
| LT-028 | Setup: Channels | Clear Recently Watched | Button |  |  |  |  |  |  |  |  | Keep |
| LT-029 | Setup: Channels | Reset Channel Names & Numbers | Button |  |  |  |  |  |  |  |  | Keep |
| LT-030 | Setup: Channels | Reset Group Names & Order | Button |  |  |  |  |  |  |  |  | Keep |
| LT-031 | Setup: Channels | Reset Channel Order | Button |  |  |  |  |  |  |  |  | Keep |
| LT-032 | Setup: Channels | Remove Copied Channels | Button |  |  |  |  |  |  |  |  | Keep |
| LT-033 | Setup: Channels | Reset EPG Assignments | Button |  |  |  |  |  |  |  |  | Keep |
| LT-034 | Setup: Groups | Show Favorites | Switch | `live/show_favorites_group` | On, Off | On | profile | yes |  |  | HomeLiveRowsViewModel, HomeRowChannels, MultiviewViewModel +2 | Keep |
| LT-035 | Setup: Groups | Show Recently Watched | Switch | `live/show_recent_group` | On, Off | On | profile | yes |  |  | HomeLiveRowsViewModel, HomeRowChannels, MultiviewViewModel +2 | Keep |
| LT-036 | Setup: Groups | Show All Channels | Switch | `live/show_all_group` | On, Off | On | profile | yes |  |  | HomeLiveRowsViewModel, HomeRowChannels, MultiviewViewModel +2 | Keep |
| LT-037 | Setup: Groups | Group by Playlist | Switch | `live/group_playlist_headings` | On, Off | On | profile | yes |  |  | HomeLiveRowsViewModel, HomeRowChannels, MuiCategoryOptions +5 | Keep |
| LT-038 | Setup: Groups | Show Channel Counts | Switch | `live/show_group_counts` | On, Off | On | profile | yes |  |  | MuiGuide, MuiLiveTv, LiveTvGuideScreen +1 | Keep |
| LT-039 | Setup: Groups | Group Icons | Switch | `live/group_icons` | On, Off | On | profile | yes |  |  | MuiGuide, MuiLiveTv | Keep |
| LT-040 | Setup: Groups | Group Order | Choice | `live/group_sort` |  | custom | profile | yes |  |  | HomeLiveRowsViewModel, HomeRowChannels, MuiCategoryOptions +2 | Keep |
| LT-041 | Setup: Groups | Group Duplicate Channels | Switch | `live/group_duplicate_channels` | On, Off | Off | profile | yes |  |  | MuiCategoryOptions, MuiLiveTv, SportsProbeHost +5 | Keep |
| LT-042 | Setup: Groups | Channel Order | Choice | `live/channel_sort` | PLAYLIST, NUMBER, NAME | PLAYLIST | profile | yes |  |  | HomeLiveRowsViewModel, HomeRowChannels, MuiCategoryOptions +11 | C-06 Rename |
| LT-043 | Setup: Groups | Number Channels 1, 2, 3… in Each Group | Switch | `live/sequential_numbers` | On, Off | Off | profile | yes |  |  | HomeLiveRowsViewModel, HomeRowChannels, LiveTvViewModelBuildUi +1 | Keep |
| LT-044 | Setup: Parental Controls | Change PIN | Opens a page |  |  |  |  |  |  |  |  | Keep |
| LT-045 | Setup: Parental Controls | Lock Adult Content Automatically | Switch | `live/lock_adult_content` | On, Off | On | profile | yes | `hasPin` |  | HomeLiveRowsViewModel, HomeRowChannels, LiveTvLauncherRows +7 | Keep |
| LT-046 | Setup: Parental Controls | Lock Playlist Logins | Switch | `live/lock_logins` | On, Off | Off | device | yes | `hasPin` |  | ParentalControls | Keep |
| LT-047 | Setup: Parental Controls | Turn Off Parental Controls | Button |  |  |  |  |  | `hasPin` |  |  | Keep |
| LT-048 | Setup: Help | Crash Report | Button |  |  |  |  |  |  |  |  | Keep |
| LT-049 | Setup: Help | Start-Up Report | Button |  |  |  |  |  |  |  |  | Keep |
| LT-050 | Setup: Help | Test Poster Lookup | Button |  |  |  |  |  | `developerToolsOn` |  |  | Keep |
| LT-051 | Setup: Help | Remote Button Tester | Button |  |  |  |  |  | `developerToolsOn` |  |  | Keep |
| LT-052 | Guide | Days Ahead | Choice | `live/epg_future_days` |  | 3 | profile | yes, performance: off until chosen |  |  | LiveTvRepositoryGuideBuild, LiveTvRepositoryGuideMatch, LiveTvRepositoryGuideRanges +8 | Keep |
| LT-053 | Guide | Past Shows Kept | Choice | `live/epg_past_hours` |  | 24 | profile | yes, performance: off until chosen |  |  | LiveTvRepositoryGuideBuild, LiveTvRepositoryGuideMatch, LiveTvRepositoryGuideRanges +7 | Keep |
| LT-054 | Guide | Clear Posters and Show Info | Button |  |  |  |  |  |  |  |  | Keep |
| LT-055 | Guide | Upcoming Reminders | Button |  |  |  |  |  |  |  |  | Keep |
| LT-056 | Playback: Opening & Channel Surfing | Starting Group | Choice | `live/open_group` | LAST, FAVORITES, DEFAULT | LAST | profile | yes |  |  | HomeRowDialogs, LiveTvGuideScreen, LiveTvViewModel +3 | Keep |
| LT-057 | Playback: Opening & Channel Surfing | Starting Page | Choice | `live/open_live_tv_tab` |  | guide | profile | yes |  |  | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +398 | Keep |
| LT-058 | Playback: Opening & Channel Surfing | Play Last Channel in the Preview | Switch | `live/resume_in_preview` | On, Off | On | profile | yes |  |  | SportsViewModel, LiveTvViewModelZap | C-21 Show only when it can work |
| LT-059 | Playback: Opening & Channel Surfing | Start in Full Screen | Switch | `live/auto_play_last` | On, Off | Off | profile | yes, performance: off until chosen |  |  | LiveTvLoadingHost, LiveTvViewModelZap | Keep |
| LT-060 | Playback: Opening & Channel Surfing | Keep Live TV Playing on Home | Switch | `live/keep_live_on_home` | On, Off | Off | profile | own list |  |  |  | Keep |
| LT-061 | Playback: Opening & Channel Surfing | Preview Channels on Home | Switch | `live/preview_home_channels` | On, Off | Off | profile | own list |  |  |  | Keep |
| LT-062 | Playback: Opening & Channel Surfing | Mute the Home Preview | Switch | `live/mute_home_preview` | On, Off | Off | profile | own list |  |  |  | C-21 Show only when it can work |
| LT-063 | Playback: Opening & Channel Surfing | Home Preview Timeout | Choice | `live/home_preview_minutes` |  | 0 | profile | own list |  |  |  | C-21 Show only when it can work |
| LT-064 | Playback: Opening & Channel Surfing | Simple Live TV | Switch | `live/simple_live_tv` | On, Off | Off | profile | yes |  |  | LiveTvPlayerScreen | Keep |
| LT-065 | Playback: Opening & Channel Surfing | OK Opens Full Screen | Switch | `live/fullscreen_on_select` | On, Off | Off | profile | yes |  |  | MuiLiveTv, LiveTvGuideScreen | C-21 Show only when it can work |
| LT-066 | Playback: Opening & Channel Surfing | Change Channel From the Names List | Switch | `live/browse_by_channel_name` | On, Off | Off | profile | yes |  |  | MuiGuide, LiveTvGuideScreen | Keep |
| LT-067 | Playback: Opening & Channel Surfing | Hold Left for Groups | Switch | `live/groups_on_hold_left` | On, Off | Off | profile | own list |  |  |  | Keep |
| LT-068 | Playback: Opening & Channel Surfing | Channel List Over the Picture | Switch | `live/overlay_mode` | On, Off | On | profile | yes |  |  | LiveTvPlayerScreen | Keep |
| LT-069 | Playback: Opening & Channel Surfing | Keep Lists Open When Changing Channel | Switch | `live/overlay_keep_open` | On, Off | Off | profile | yes |  |  | MultiviewViewModel, LiveTvOverlayMode, LiveTvPlayerScreen | Keep |
| LT-070 | Playback: Opening & Channel Surfing | Show Schedule Beside the List | Switch | `live/overlay_show_details` | On, Off | On | profile | yes | `overlayMode` |  | LiveTvOverlayMode | Keep |
| LT-071 | Playback: Opening & Channel Surfing | Channel Up / Down Moves Within | Choice | `live/zap_mode` | GROUP, ALL | GROUP | profile | yes |  |  | HomeRowDialogs, LiveTvViewModelZap, WatchStatsDialog +1 | Keep |
| LT-072 | Playback: Opening & Channel Surfing | Fast Channel Changes | Choice | `live/channels_ahead` |  | 0 | profile | yes |  |  | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +399 | Keep |
| LT-073 | Playback: Opening & Channel Surfing | Channel Surfing (Browse Before Switching) | Switch | `live/channel_surf` | On, Off | Off | profile | yes |  |  | LiveTvPlayerScreen | Keep |
| LT-074 | Playback: Opening & Channel Surfing | Reverse Channel Up / Down | Switch | `live/reverse_zap` | On, Off | Off | profile | yes |  |  | LiveTvViewModelZap | Keep |
| LT-075 | Playback: Opening & Channel Surfing | Quick Channels | Choice | `live/panel_row_opens` |  | Off | profile | yes |  |  | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +398 | Keep |
| LT-076 | Playback: Opening & Channel Surfing | Channel Order | Choice | `live/channel_order` |  |  | profile | yes |  |  | InstalledApps, EpgDatabase, EpgDatabaseReads +24 | C-06 Rename |
| LT-077 | Playback: Opening & Channel Surfing | Info Bar Stays For | Choice | `live/banner_seconds` |  | 5 | profile | yes |  |  | LiveTvPlayerScreen | Keep |
| LT-078 | Playback: Quick Channels | Show Quick Channels | Switch | `live/panel_row` | On, Off |  | profile | yes |  |  | LiveTvPlayerScreen | Keep |
| LT-079 | Playback: Quick Channels | Opens On | Choice | `live/panel_row_opens` |  | last | profile | yes |  |  | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +398 | Keep |
| LT-080 | Playback: Quick Channels | Add a Playlist Group… | Button |  |  |  |  |  |  |  |  | Keep |
| LT-081 | Playback: Channel Order (backups) | Group By | Choice | `live/backup_group_by` |  |  | profile | yes |  |  | BackupOrder, SportsGameParts, BackupSectionsUi +1 | Keep |
| LT-082 | Playback: Channel Order (backups) | Add a Preferred Group | Button |  |  |  |  |  |  |  |  | Keep |
| LT-083 | Playback: Channel Order (backups) | Back to Default Order | Button |  |  |  |  |  |  |  |  | Keep |
| LT-084 | Playback: Picture, Sound & Clock | Show Clock | Choice | `live/clock_mode` |  | panel | profile | yes |  |  | HomeRowDialogs, LiveTvPlayerScreen, OnScreenClock +3 | Keep |
| LT-085 | Playback: Picture, Sound & Clock | Clock Position | Choice | `live/clock_position` |  | top_right | profile | yes | `clockMode == "always"` |  | HomeRowDialogs, OnScreenClock, WatchStatsDialog +1 | C-15 Group |
| LT-086 | Playback: Picture, Sound & Clock | Clock Size | Choice | `live/clock_size` |  | medium | profile | yes | `clockMode == "always"` |  | HomeRowDialogs, OnScreenClock, WatchStatsDialog +1 | C-15 Group |
| LT-087 | Playback: Picture, Sound & Clock | Clock Opacity | Choice | `live/clock_opacity` |  | 70 | profile | yes | `clockMode == "always"` |  | HomeRowDialogs, OnScreenClock, WatchStatsDialog +1 | C-15 Group |
| LT-088 | Playback: Picture, Sound & Clock | Clock Background | Switch | `live/clock_background` | On, Off | On | profile | yes | `clockMode == "always"` |  | OnScreenClock | C-15 Group |
| LT-089 | Playback: Picture, Sound & Clock | Captions On by Default | Switch | `live/captions_by_default` | On, Off | Off | profile | yes |  |  | LiveTvPlaybackController, LiveTvPlaybackListener, LiveTvPlaybackTracks +2 | Keep |
| LT-090 | Playback: Picture, Sound & Clock | Subtitle Size | Slider | `live/subtitle_size_percent` |  | LiveSubtitleAppearance() | profile | yes |  |  | LiveTvPlayerView, SubtitleSlots | Keep |
| LT-091 | Playback: Picture, Sound & Clock | Subtitle Position | Slider | `live/subtitle_vertical_offset_percent` |  | LiveSubtitleAppearance() | profile | yes |  |  | LiveTvPlayerView | Keep |
| LT-092 | Playback: Picture, Sound & Clock | Audio Sync Per Channel | Choice | `channel audio sync store` |  |  | device | no |  |  |  | Keep |
| LT-093 | Playback: Picture, Sound & Clock | Audio Passthrough | Switch | `live/audio_passthrough` | On, Off | On | profile | yes, performance: off until chosen |  |  | LiveTvPlaybackController, LiveTvPlaybackEngine, LiveTvPlayerHooks | Keep |
| LT-094 | Playback: Picture, Sound & Clock | Match Frame Rate | Choice | `live/frame_rate_mode` |  | OFF | profile | yes, performance: off until chosen |  |  | TvSetup, HomeRowDialogs, LiveTvPlayerScreen +2 | Keep |
| LT-095 | Playback: Picture, Sound & Clock | Resolution Matching | Switch | `live/match_resolution` | On, Off | Off | profile | own list |  |  |  | C-22 Rename |
| LT-096 | Playback: Picture, Sound & Clock | Pause and Rewind Live TV | Switch | `live/timeshift_enabled` | On, Off | On | profile | yes, performance: off until chosen |  |  | LiveTvPlaybackController, LiveTvPlaybackTune, LiveTvPlayerHooks | C-14 Merge |
| LT-097 | Playback: Picture, Sound & Clock | Rewind Anytime | Switch | `live/rewind_always` | On, Off | Off | profile | yes, performance: off until chosen |  |  | ChannelAhead, LiveTvPlaybackController, LiveTvPlaybackShift +2 | C-14 Merge |
| LT-098 | Playback: Picture, Sound & Clock | Keep Up To | Choice | `live/timeshift_minutes` |  | 10 | profile | yes, performance: off until chosen | `timeshiftEnabled` |  | InnertubeParser, EnhancedLrc, LrcLib +77 | Keep |
| LT-099 | Playback: Picture, Sound & Clock | Faster Catch-Up Skipping | Switch | `live/catchup_cache` | On, Off | On | profile | yes, performance: off until chosen |  |  | LiveTvPlaybackController, LiveTvPlaybackRecovery, LiveTvPlaybackTune +1 | Keep |
| LT-100 | Playback: Picture, Sound & Clock | Prefer HLS for Catch-Up | Switch | `live/catchup_prefer_hls` | On, Off | On | profile | yes |  |  | LiveTvRecordingScheduler, LiveTvSettingsViewModel, LiveTvViewModelCatchup | Keep |
| LT-101 | Playback: Picture, Sound & Clock | Buffer Size | Choice | `live/buffer_size` |  | normal | profile | yes, performance: off until chosen |  |  | StalkerWire, LyricLine, MainSidebarLegacy +238 | Keep |
| LT-102 | Playback: Picture, Sound & Clock | Adaptive Live TV Buffer | Switch | `live/adaptive_live_buffer` | On, Off | Off | profile | yes, performance: off until chosen |  |  | LiveTvPlaybackController, LiveTvPlayerHooks | Keep |
| LT-103 | Playback: Picture, Sound & Clock | Reconnect Automatically | Switch | `live/auto_reconnect` | On, Off | On | profile | yes |  |  | MultiviewPlaybackSession, MultiviewScreen, MultiviewViewModel +4 | Keep |
| LT-104 | Playback: Picture, Sound & Clock | Switch to a Backup Channel | Switch | `live/auto_backup_channel` | On, Off | On | profile | yes |  |  | MultiviewViewModel, SportsRepository, LiveTvViewModelBackups | Keep |
| LT-105 | Recordings | Own Recording Folder for This Profile | Switch | `live/recording_storage` | On, Off |  | profile | yes |  |  | LiveTvPlayerHooks, LiveTvRecorder | Keep |
| LT-106 | Recordings | Save Recordings To | Choice | `live/recording_storage` |  |  | profile | yes |  |  | LiveTvPlayerHooks, LiveTvRecorder | Keep |
| LT-107 | Recordings | Network Folder | Choice | `live/network_folder` |  | distinctUntilChanged() | device | yes, performance: off until chosen | `networkConfig != null` |  | NetworkFolderStore | Keep |
| LT-108 | Recordings | Network Folder Location | Choice | `live/network_folder` |  |  | device | yes, performance: off until chosen | `networkConfig.awayHost.isNotBlank() and networkConfig != null` |  | NetworkFolderStore | Keep |
| LT-109 | Recordings | Space to Use on This Device | Choice | `shared:livetv_network_folder_info/buffer_mb` |  |  | device | yes, performance: off until chosen | `chosen?.isNetwork == true` |  | NetworkFolderStore | Keep |
| LT-110 | Recordings | Show Skip Commercials Button (BETA) | Switch | `live/show_commercial_skip` | On, Off | Off | profile | yes |  | page gear panel | LiveTvPlayerScreen | Keep |
| LT-111 | Recordings | Detect Commercials on This Device (BETA) | Switch | `live/detect_recording_commercials` | On, Off | Off | profile | yes |  |  | LiveTvRecorder, RecordingCommercialScans, RecordingsScreen | Keep |
| LT-112 | Recordings | Auto-skip Commercials (BETA) | Switch | `live/auto_skip_commercials` | On, Off | Off | profile | yes, performance: off until chosen |  | page gear panel | LiveTvPlayerScreen | Keep |
| LT-113 | Recordings | Start Recording Early | Choice | `live/record_pre_minutes` |  | 2 | profile | yes |  | page gear panel | LiveTvRecordingScheduler, RecordingsScreen, SportsViewModel | Keep |
| LT-114 | Recordings | Keep Recording After | Choice | `live/record_post_minutes` |  | 5 | profile | yes |  | page gear panel | LiveTvRecordingScheduler, RecordingsScreen, SportsViewModel +1 | Keep |
| LT-115 | Recordings | When Storage Runs Low | Choice | `live/recording_space_rule` |  | STOP | profile | yes |  |  | LiveTvRecorder | Keep |
| LT-116 | Recordings | Recording Optimization | Choice | `live/recording_optimization` |  | OFF | profile | yes, performance: off until chosen |  |  | HomeRowDialogs, LiveTvRecorder, WatchStatsDialog +1 | Keep |
| LT-117 | Recordings | Delete Recordings After | Choice | `live/recording_keep_days` |  | 0 | profile | yes, performance: off until chosen |  |  | LiveTvRecorder | Keep |
| LT-118 | Integration: Home Screen & Nuvio | Live TV Row on the Home Screen | Switch | `live/home_row_hidden_profiles` | On, Off |  | device | yes |  |  | HomePreview, HomeRowsSetupViewModel, LiveTvHomeRow | C-04 Keep in Home Content only |
| LT-119 | Integration: Home Screen & Nuvio | Channels in the Row | Choice | `live/home_row_source` |  | favorites | profile | yes | `homeRowOn` |  | HomeRowChannels, HomeRowDialogs, LiveTvHomeRow +3 | C-04 Keep in Home Content only |
| LT-120 | Integration: Home Screen & Nuvio | Row Title | Choice | `live/home_row_title` |  |  | profile | yes | `homeRowOn` |  | HomeRowDialogs, LiveTvHomeRow, MuiCategoryOptions +38 | C-04 Keep in Home Content only |
| LT-121 | Integration: Home Screen & Nuvio | Row Order | Choice | `live/home_row_sort` |  | yours | profile | yes | `homeRowOn` |  | HomeRowChannels, HomeRowDialogs, LiveTvHomeRowViewModel +2 | C-04 Keep in Home Content only |
| LT-122 | Integration: Home Screen & Nuvio | Hide Channels with No Listings | Switch | `live/home_row_hide_placeholders` | On, Off | On | profile | yes | `homeRowOn` |  | HomeMusicRowChoices, HomeRowChannels, HomeRowDialogs +24 | C-04 Keep in Home Content only |
| LT-123 | Integration: Home Screen & Nuvio | OK Opens the Guide | Switch | `live/home_row_opens_guide` | On, Off | Off | profile | yes | `homeRowOn` |  | HomeMusicRowChoices, HomeRowDialogs, LiveTvHomeRow +23 | C-04 Keep in Home Content only |
| LT-124 | Integration: Home Screen & Nuvio | Show What's Next | Switch | `live/home_row_show_next` | On, Off | Off | profile | yes | `homeRowOn` |  | HomeMusicRowChoices, HomeRowDialogs, LiveTvHomeRow +23 | C-04 Keep in Home Content only |
| LT-125 | Integration: Home Screen & Nuvio | Compact Cards | Switch | `live/home_row_compact` | On, Off | Off | profile | yes | `homeRowOn` |  | HomeMusicRowChoices, HomeRowDialogs, LiveTvHomeRow +23 | C-04 Keep in Home Content only |
| LT-126 | Integration: Search & Streams | Preview Channels Behind Search | Switch | `live/search_preview` | On, Off | On | profile | yes, performance: off until chosen |  |  | MuiSearch, LiveTvSearch | Keep |
| LT-127 | Integration: Search & Streams | On Demand in Streams | Switch | `live/on_demand_in_streams` | On, Off | On | profile | yes | `!onDemandFirst` |  | OnDemandFirst | C-05 Move to On Demand, merge |
| LT-128 | Integration: Search & Streams | On Demand Tab Position | Choice | `live/on_demand_streams_position` |  | LAST | profile | yes | `!onDemandFirst` |  | HomeRowDialogs, OnDemandFirst, OnDemandRepository +2 | C-05 Move to On Demand, merge |
| LT-129 | Integration: Search & Streams | Let Auto-Play Pick On Demand | Switch | `live/on_demand_auto_play` | On, Off | Off | profile | yes | `!onDemandFirst` |  | OnDemandRepository | C-05 Move to On Demand |
| LT-130 | Integration: Search & Streams | Play From On Demand First | Switch | `live/on_demand_first` | On, Off |  | profile | yes |  |  | OnDemandFirst, OnDemandRepository | C-05 Move to On Demand |
| LT-131 | Integration: Search & Streams | Search Results Order | Choice | `live/search_order` | order of Live TV, On Demand, Movies & Series |  | profile | yes |  |  | AccessibilityWatchdog, UsenetSourceSettings, MuiSearch +10 | Keep |
| LT-132 | Setup: Parental Controls | PIN | Choice | `live/parental_pin` | 4 digits |  | device | yes |  |  | HomeLiveRowsViewModel, HomeRowChannels, MuiCategoryOptions +5 | Keep |

## Sports

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| SPO-001 |  | Channel Checks | Choice | `live/sports (one value)` |  |  | profile | yes |  |  |  | Keep |
| SPO-002 |  | Sports Is Turned Off | Button |  |  |  |  |  | `!showInSidebar) item(key = "off"` |  |  | Keep |
| SPO-003 |  | Teams and Leagues I Follow | Choice | `live/sports_mine` |  | data | profile | yes |  |  | AlertSources, PhoneAlerts, PagesInUse +3 | Keep |
| SPO-004 |  | Arrange My Sports | Choice | `live/sports` |  | Off | profile | yes, performance: off until chosen |  |  | OfflineRecognizer, StalkerClient, StalkerGuideReader +1433 | Keep |
| SPO-005 |  | Leagues From | Choice | `live/sports (one value)` |  |  | profile | yes |  |  |  | Keep |
| SPO-006 |  | Hide Scores | Switch | `live/sports (one value)` | On, Off | Off | profile | yes |  | page gear panel |  | Keep |
| SPO-007 |  | Score Delay | Choice | `live/sports (one value)` |  | 30 | profile | yes | `!hideScores` |  |  | Keep |
| SPO-008 |  | Match Card Design | Choice | `live/sports (one value)` |  | gradient | profile | yes |  |  |  | Keep |
| SPO-009 |  | Point Spread | Switch | `live/sports (one value)` | On, Off | Off | profile | yes |  |  |  | Keep |
| SPO-010 |  | Score on the Info Bar | Switch | `live/sports (one value)` | On, Off | On | profile | yes |  |  |  | Keep |
| SPO-011 |  | Game Card on the Info Panel | Switch | `live/sports (one value)` | On, Off | On | profile | yes | `scoreOnInfoBar` |  |  | Keep |
| SPO-012 |  | Pinned Scoreboards | Switch | `live/sports (one value)` | On, Off | On | profile | yes |  |  |  | Keep |
| SPO-013 |  | Score Pop-ups While Watching | Switch | `live/sports (one value)` | On, Off | On | profile | yes |  |  |  | Keep |
| SPO-014 |  | Video Window in Sports | Switch | `live/sports` | On, Off | On | profile | yes, performance: off until chosen |  | page gear panel | OfflineRecognizer, StalkerClient, StalkerGuideReader +1433 | Keep |
| SPO-015 |  | Only Games on My Channels | Switch | `live/sports (one value)` | On, Off | Off | profile | yes |  | page gear panel |  | Keep |
| SPO-016 |  | Include Hidden Groups | Switch | `live/sports (one value)` | On, Off | Off | profile | yes |  |  |  | Keep |
| SPO-017 |  | Best Channel First | Switch | `live/sports (one value)` | On, Off | On | profile | yes |  | page gear panel |  | Keep |
| SPO-018 |  | Game Autoplay | Choice | `live/sports (one value)` |  |  | profile | yes |  |  |  | Keep |
| SPO-019 |  | Streams to Check | Choice | `live/sports (one value)` |  | DEFAULT_CHECKS | profile | yes | `gameAutoplay == SportsAutoplayMode.CHECK` |  |  | Keep |
| SPO-020 |  | Remind Me About My Teams | Switch | `live/sports (one value)` | On, Off | On | profile | yes |  | page gear panel |  | Keep |
| SPO-021 |  | How Early | Choice | `live/sports (one value)` |  | 15 | profile | yes |  |  |  | Keep |
| SPO-022 |  | Switch to the Game Automatically | Switch | `live/sports (one value)` | On, Off | Off | profile | yes |  |  |  | Keep |
| SPO-023 |  | Scoring Alerts for My Teams | Switch | `live/sports (one value)` | On, Off | Off | profile | yes |  | page gear panel |  | Keep |
| SPO-024 |  | Channel Order | Choice | `live/channel_order` |  |  | profile | yes |  |  | InstalledApps, EpgDatabase, EpgDatabaseReads +24 | C-06 Rename |
| SPO-025 |  | Find Channels Again | Button |  |  |  |  |  |  |  |  | Keep |
| SPO-026 |  | Channels From | Choice | `live/sports (one value)` |  |  | profile | yes |  |  |  | Keep |
| SPO-027 |  | Preferred Channel Groups | Choice | `live/sports (one value)` |  | emptySet() | profile | yes |  |  |  | Keep |
| SPO-028 |  | Your Channel Links | Choice | `live/sports (one value)` |  |  | profile | yes |  |  |  | Keep |
| SPO-029 |  | Forget My Channel Fixes | Button |  |  |  |  |  |  |  |  | Keep |
| SPO-030 |  | Show Highlights | Switch | `live/sports (one value)` | On, Off | On | profile | yes |  |  |  | Keep |
| SPO-031 |  | Show Condensed Games | Switch | `live/sports (one value)` | On, Off | On | profile | yes |  |  |  | Keep |

## nuTube

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| NUT-001 |  | Cancel | Button |  |  |  |  |  |  |  |  | Keep |
| NUT-002 |  | Account | Opens a page |  |  |  |  |  |  |  |  | Keep |
| NUT-003 |  | Sign In | Button |  |  |  |  |  |  |  |  | Keep |
| NUT-004 |  | Preview on Highlight | Choice | `youtube_settings` |  |  | profile | yes | `!com.nuvio.tv.mobile.rememberIsPhoneDevice()` | page gear panel |  | Keep |
| NUT-005 |  | Subtitles On by Default | Switch | `youtube_settings` | On, Off |  | profile | yes |  |  |  | Keep |
| NUT-006 |  | Country for Videos | Choice | `youtube_settings` |  |  | profile | yes |  |  |  | Keep |
| NUT-007 |  | Keep Playing | Switch | `youtube_settings` | On, Off |  | profile | yes |  | page gear panel |  | Keep |
| NUT-008 |  | Keep Videos Playing When You Back Out | Switch | `youtube_settings` | On, Off |  | profile | yes |  |  |  | Keep |
| NUT-009 |  | Playback Compatibility | Choice | `youtube_settings` |  |  | device | no, this device |  |  |  | Keep |
| NUT-010 |  | Codec | Choice | `youtube_settings` |  |  | device | no, this device |  |  |  | Keep |
| NUT-011 |  | Audio Preference | Choice | `youtube_settings` |  |  | profile | yes |  |  |  | Keep |
| NUT-012 |  | Starting Quality | Choice | `youtube_settings` |  |  | device | no, this device |  |  |  | Keep |
| NUT-013 |  | Loudness | Choice | `youtube_settings` |  |  | profile | yes |  |  |  | Keep |
| NUT-014 |  | Skip Segments | Switch | `youtube_settings` | On, Off |  | profile | yes |  | page gear panel |  | Keep |
| NUT-015 |  | Say What Was Skipped | Switch | `youtube_settings` | On, Off |  | profile | yes | `sponsorOn` |  |  | Keep |
| NUT-016 |  | Segment Types | Choice | `youtube_settings` |  |  | profile | yes | `sponsorOn` |  |  | Keep |
| NUT-017 |  | Continue Watching on Home | Switch | `youtube_settings` | On, Off |  | profile | yes |  |  |  | Keep |
| NUT-018 |  | Reopen the Last Tab | Switch | `youtube_settings` | On, Off |  | profile | yes |  |  |  | Keep |
| NUT-019 |  | Reorder Tabs | Opens a page |  |  |  |  |  |  |  |  | Keep |
| NUT-020 |  | Visible Tabs | Choice | `youtube_settings` |  |  | profile | yes |  |  |  | Keep |
| NUT-021 |  | Hide Shorts | Switch | `youtube_settings` | On, Off |  | profile | yes |  | page gear panel |  | Keep |
| NUT-022 |  | Hide What You've Seen | Switch | `youtube_settings` | On, Off |  | profile | yes |  | page gear panel |  | Keep |
| NUT-023 |  | Hide Not-Yet-Live Videos | Switch | `youtube_settings` | On, Off |  | profile | yes |  |  |  | Keep |
| NUT-024 |  | Block a Word | Opens a page |  |  |  |  |  | `!addingWord` |  |  | Keep |
| NUT-025 |  | Press OK to unblock | Opens a page |  |  |  |  |  |  |  |  | Keep |
| NUT-026 |  | Blocked channel. Press OK to unblock | Opens a page |  |  |  |  |  |  |  |  | Keep |
| NUT-027 |  | Honest Titles | Switch | `youtube_settings` | On, Off |  | profile | yes |  |  |  | Keep |
| NUT-028 |  | Real Thumbnails | Switch | `youtube_settings` | On, Off |  | profile | yes |  |  |  | Keep |
| NUT-029 |  | Card Size | Choice | `youtube_settings` |  |  | profile | yes |  |  |  | Keep |
| NUT-030 |  | Ask Before Skipping | Choice | `nutube_sponsor_choices, nutube_still_watching, nutube_hidden_rows` |  |  | profile | yes |  |  |  | Keep |
| NUT-031 |  | Offer to jump to the highlight | Switch | `nutube_sponsor_choices, nutube_still_watching, nutube_hidden_rows` | On, Off |  | profile | yes |  |  |  | Keep |
| NUT-032 |  | Ask If You're Still Watching | Choice | `nutube_sponsor_choices, nutube_still_watching, nutube_hidden_rows` |  |  | profile | yes |  |  |  | Keep |
| NUT-033 |  | Hidden Home Rows | Choice | `nutube_sponsor_choices, nutube_still_watching, nutube_hidden_rows` |  |  | profile | yes |  |  |  | Keep |

## Music

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| MUS-001 | Playback | Audio Quality | Choice | `media:music/audio_quality` | Low, Medium, High | High | profile | yes |  |  |  | Keep |
| MUS-002 | Playback | Autoplay | Choice | `media:music/autoplay` | On, Off | On | profile | yes |  |  |  | Keep |
| MUS-003 | Playback | Track Transition | Choice | `media:music/fade_seconds` | Gapless, Fade 2s, Fade 4s | Gapless | profile | yes |  |  |  | Keep |
| MUS-004 | Playback | Skip Silence | Choice | `media:music/skip_silence` | On, Off | Off | profile | yes |  |  |  | Keep |
| MUS-005 | Sound | Playback Speed | Choice | `media:music/playback_speed` | speeds | 1x | profile | yes |  |  |  | Keep |
| MUS-006 | Sound | Equalizer | Choice | `media:music/equalizer_preset` | presets | Off | profile | yes |  |  |  | Keep |
| MUS-007 | Radio | Radio Country | Choice | `nuvio_radio (this device)` | countries | Last used | device | no |  |  |  | Keep |
| MUS-008 | Radio | Scrobble Radio | Choice | `nuvio_radio_scrobble` | On, Off |  | profile | yes |  |  |  | Keep |
| MUS-009 | Timer | Sleep Timer | Choice | `nothing kept` | lengths | Off | device | no |  |  |  | Keep |
| MUS-010 | Home | Pin Your Library | Choice | `nuvio_music_home_rows` | On, Off |  | profile | yes |  |  |  | Keep |
| MUS-011 | Home | Home Screen Rows | Choice | `nuvio_music_home_rows` | order and hidden |  | profile | yes |  |  |  | Keep |

## On Demand

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| OD-001 |  | Update Movies & Series Now | Button |  |  |  |  |  |  |  |  | Keep |
| OD-002 |  | Movies & Series from … | Switch | `live/playlists` | On, Off |  | device | yes |  |  | StalkerClient, StalkerGuideRecovery, StalkerWire +1278 | Keep |
| OD-003 |  | Default Sort Order | Choice | `live/vod_default_sort` |  |  | profile | yes |  | page gear panel | TvLinkQuestion, CalendarLiveMenu, CalendarScreen +71 | Keep |
| OD-004 |  | Merge Duplicates | Switch | `live/vod_merge_duplicates` | On, Off | On | profile | yes |  | page gear panel | OnDemandViewModel, OnDemandViewModelBrowse, OnDemandViewModelHomeActions +3 | Keep |
| OD-005 |  | Hide Non-English Titles | Switch | `live/vod_hide_non_english` | On, Off | Off | profile | yes |  | page gear panel | OnDemandRepository, OnDemandViewModel | Keep |
| OD-006 |  | Play Straight from My Provider | Switch | `live/on_demand_play_direct` | On, Off | Off | profile | yes |  | page gear panel | OnDemandPlay, OnDemandRepository | Keep |
| OD-007 |  | Use Posters from My Addons | Switch | `live/on_demand_addon_posters` | On, Off | On | profile | yes |  |  | OnDemandViewModelBrowse | Keep |
| OD-008 |  | Show Hidden Categories | Choice | `live/vod_hidden_categories` |  |  | profile | yes |  |  | OnDemandRepository, OnDemandRepositoryLookup, OnDemandViewModel +4 | Keep |

## Calendar

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| CAL-001 |  | New Episode Cards | Switch | `live/calendar_new_episode_cards` | On, Off | On | profile | yes |  |  | CalendarRepositoryFollow, CalendarRepositoryLive | Keep |
| CAL-002 |  | Your Shows in the Upcoming Row | Switch | `live/calendar_upcoming_row` | On, Off | On | profile | yes |  |  | CalendarRepositoryFollow, CalendarRepositoryLive | Keep |
| CAL-003 |  | Games for Teams You Follow | Switch | `live/calendar_sports` | On, Off | On | profile | yes |  |  | CalendarRepositoryBuild, CalendarRepositoryFollow | Keep |
| CAL-004 |  | Hide Spoilers | Switch | `live/calendar_hide_spoilers` | On, Off | On | profile | yes |  |  | CalendarRepositoryEpisodes, CalendarRepositoryFollow | Keep |
| CAL-005 |  | Opens In | Choice | `live/calendar_view` |  | LIST | profile | yes |  |  | CalendarScreen, CalendarViewModel | Keep |
| CAL-006 |  | Picking an Episode in Your Guide | Choice | `live/calendar_ok_action` |  | LIVE | profile | yes |  | page gear panel | MainSidebarLegacy, MainSidebarModern, ModernSidebarBlurPanel +399 | Keep |
| CAL-007 |  | Saved Channels | Choice | `live/calendar_channel_picks` |  |  | profile | yes |  |  | CalendarRepository | Keep |
| CAL-008 |  | Your Country | Choice | `live/calendar_country` |  | US | profile | yes |  |  | CalendarRepositoryBuild, CalendarRepositoryEpisodes, CalendarRepositoryFollow +1 | Keep |
| CAL-009 |  | Airing Today: Leave Out News and Talk Shows | Switch | `live/calendar_skip_news_talk` | On, Off | On | profile | yes |  | page gear panel | CalendarRepositoryEpisodes, CalendarViewModel | Keep |
| CAL-010 |  | Look Up All Shows Again | Button |  |  |  |  |  |  |  |  | Keep |

## Remote & Buttons

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| RB-001 |  | Enable Button Mapper | Switch | `button mappings` | On, Off |  | profile | yes |  |  |  | Keep |
| RB-002 |  | Customize Home Button | Switch | `button mappings` | On, Off |  | profile | yes |  |  |  | Keep |
| RB-003 |  | Add Button Mapping | Button |  |  |  |  |  |  |  |  | Keep |
| RB-004 |  | Single: … • Double: … • Long: … | Button |  |  |  |  |  |  |  |  | Keep |
| RB-005 |  | Restore Default Home Assignments | Button |  |  |  |  |  | `homeMapping == null // !homeMapping.matchesFactoryHomeDefaults() // !persistedState.homeCustomizationEnabled` |  |  | Keep |
| RB-006 |  | Reset to Defaults | Button |  |  |  |  |  |  |  |  | Keep |

## VPN

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| V-001 |  | WireGuard | Button |  |  |  |  |  |  |  |  | Keep |
| V-002 |  | OpenVPN | Button |  |  |  |  |  |  |  |  | Keep |
| V-003 |  | Add From Your Phone | Button |  |  |  |  |  |  |  |  | Keep |
| V-004 |  | Automatic Protection | Choice | `VPN store` |  |  | profile | yes |  |  |  | Keep |
| V-005 |  | Apply VPN Settings To | Choice | `VPN store` |  |  | profile | yes |  |  |  | Keep |
| V-006 |  | Allow LAN Access | Switch | `VPN store` | On, Off |  | profile | yes |  |  |  | Keep |
| V-007 |  | Live TV Outside the VPN | Switch | `VPN store` | On, Off |  | profile | yes |  |  |  | Keep |

## Advanced

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| ADV-001 | Experience; Performance & Navigation | Switch to Essential | Button |  |  |  |  |  |  |  |  | Keep |
| ADV-002 | Experience; Performance & Navigation | Fast Horizontal Navigation | Switch | `profile:layout_settings/fast_horizontal_navigation_enabled` | On, Off | Off | profile | yes | `!com.nuvio.tv.mobile.rememberIsPhoneDevice()` |  | MainActivity, MainUiPrefs, DpadThrottleModifier | Keep |
| ADV-003 | Experience; Performance & Navigation | Nuvio Focus Scrolling | Switch | `profile:layout_settings/smooth_bring_into_view_enabled` | On, Off | On | profile | yes | `!com.nuvio.tv.mobile.rememberIsPhoneDevice()` |  | MainActivity, MainUiPrefs | C-24 Rename |
| ADV-004 | Experience; Performance & Navigation | RGB565 Image Decoding | Switch | `shared:image_performance/rgb565_enabled` | On, Off | On | device | yes, performance: off until chosen |  |  |  | C-24 Rename |
| ADV-005 | Experience; Performance & Navigation | Hardware Image Decoding | Switch | `shared:image_performance/hardware_bitmaps_enabled` | On, Off | Off | device | yes, performance: off until chosen |  |  |  | C-24 Rename |
| ADV-006 | App Language | App Language | Choice | `shared:app_locale/locale_tag` |  |  | device | yes |  |  | NuvioApplication, AskPhonePage, AskService +6 | Keep |
| ADV-007 | Performance & Navigation | Performance Mode | Choice | `performance mode store` |  |  | device | no |  |  |  | Keep |
| ADV-008 | Startup & Exit | Startup Splash | Switch | `global:profile_preferences/startup_splash_enabled` | On, Off | On | device | yes |  |  | MainActivity, ProfileManager | Keep |
| ADV-009 | Startup & Exit | Remember Last Profile | Switch | `global:profile_preferences/remember_last_profile_enabled` | On, Off |  | device | yes |  |  | MainActivity, ProfileManager, ProfileIdleReturn | C-08 Move to Account & Profiles |
| ADV-010 | Diagnostics | Sentry Crash Reports | Switch | `global:sentry/enabled` | On, Off | On | device | yes |  |  | AuthManager, LauncherVolumeKeys, NavigationSounds +21 | Keep |
| ADV-011 | Diagnostics | Playback Issue Reports | Switch | `profile:player_settings/playback_issue_reports_enabled` | On, Off | Off | profile | yes |  |  | MobileNuTubeControls, PlayerControlsOverlay, PlayerLoadingDiagnostics +4 | Keep |
| ADV-012 | Diagnostics | Playback Stats Overlay | Switch | `global:device_player/player_stats_hud_enabled` | On, Off |  | device | yes |  |  | PlayerRuntimeControllerObservers | Keep |
| ADV-013 | Network Tests; Cache; DV Diagnostics | Running Speed Test | Button |  |  |  |  |  |  |  |  | Keep |
| ADV-014 | Network Tests; Cache; DV Diagnostics | Running... | Button |  |  |  |  |  |  |  |  | Keep |
| ADV-015 | Network Tests; Cache; DV Diagnostics | Clear Continue Watching Cache | Button |  |  |  |  |  |  |  |  | Keep |
| ADV-016 | Network Tests; Cache; DV Diagnostics | Conversion Mode | Choice | `profile:player_settings/dv7_libdovi_mode_override` |  |  | profile | yes, performance: off until chosen |  |  | PlayerRuntimeControllerInitialization | C-23 Move to Expert Video |

## About

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| ABT-001 | Updates | Update Channel | Choice | `global:updates/update_channel` |  |  | device | yes | `!privateTester` |  | UpdateJobService, UpdateViewModel | Keep |
| ABT-002 | Updates | Automatic Update Banner | Switch | `global:updates/update_banner_enabled` | On, Off | On | device | yes |  |  | UpdateJobService, UpdateOnWake, UpdateViewModel | Keep |
| ABT-003 | Updates | Optimize Updates During Install | Switch | `global:updates/optimize_during_install` | On, Off | Off | device | yes, performance: off until chosen | `optimizeDuringInstallSupported` |  | UpdateViewModel, LauncherUpdateBanner, UpdateBanner | Keep |
| ABT-004 | Updates | Install Updates Automatically | Switch | `global:updates/auto_install_enabled` | On, Off | Off | device | yes, performance: off until chosen | `autoInstallSupported` |  | UpdateJobService, UpdateOnWake, UpdateViewModel | Keep |
| ABT-005 | Updates | Notify After Automatic Updates | Switch | `updates/auto_install_notice_enabled` | On, Off |  | device | no | `autoInstallEnabled and autoInstallSupported` |  |  | Keep |
| ABT-006 | Updates | Check for Updates | Button |  |  |  |  |  |  |  |  | Keep |
| ABT-007 |  | Privacy Policy | Button |  |  |  |  |  |  |  |  | Keep |
| ABT-008 |  | Support Nuvio | Button |  |  |  |  |  | `AppFeaturePolicy.supportNuvioEnabled` |  |  | Keep |
| ABT-009 |  | Licenses & Attribution | Button |  |  |  |  |  |  |  |  | Keep |

## Debug (debug builds)

| ID | Section | Name | Kind | Stored as | Choices | Default | Kept per | Synced | Shown when | Also in | Read by | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| DBG-001 |  | Account Tab | Switch | `global:diagnostic_preferences/account_tab_enabled` | On, Off | Off | device | yes |  |  |  | C-27 Remove the row |
| DBG-002 |  | Sync Code Features | Switch | `global:diagnostic_preferences/sync_code_features_enabled` | On, Off | Off | device | yes, performance: off until chosen |  |  |  | C-27 Remove the row |
| DBG-003 |  | Compose Highlighter | Switch | `profile:layout_settings/compose_highlighter_enabled` | On, Off | Off | profile | yes |  |  | MainActivity, MainUiPrefs | Keep |
| DBG-004 |  | Enable BUFFER Logs | Switch | `profile:player_settings/enable_buffer_logs` | On, Off | Off | profile | yes, performance: off until chosen |  |  | PlayerRuntimeControllerObservers | Keep |

## Settings that are shown outside Settings

These change the same stored values unless it says "only here".

| Where | What it holds |
|---|---|
| Page gear panels (`PageSettingsPanels.kt`) | The common rows of Sports, nuTube, Recordings, Downloads, Calendar and On Demand. Calendar's "Unwatched Only" (`live/calendar_hide_watched`) is **only here** |
| Guide gear (`GuideGearPanel.kt`, `MuiGuideDisplay.kt`, `GuideFiltersPanel.kt`) | Live TV look, info panel parts, groups, starting page; channel filters by language and listings (`live/guide_filter_*`) **only here** |
| Live TV player gear (`LiveTvGearPanel.kt`, `ModernGear.kt`, `LiveTvPlayerPanel.kt`) | Info bar time and darkness, Play Bar Layout, Quick Channels; screen size (`live/aspect_mode`), replay speed and bar parts (`live/bar_hidden`) **only here** |
| Search (`MuiSearch.kt`) | What Search opens on, how results look, which kinds to search (`live/search_*`, `live/guide_search_*`, `live/vod_search_*`) **only here**, except the results order and the preview |
| Movie player | Picture size, sound boost, centre level, last speed and subtitles **only here** |
| Source list (`StreamListFilterMenu.kt`) | Sort order; words to leave out (`player_settings/stream_list_words`) **only here** |
| nuTube | Live chat place, size and colour; Preview While Scrolling on phones **only here** |
| Watch Party (`PartyLook`) | Messages shown, corner, size, background, no spoilers **only here** |
| Profiles | Daily Limit and Locked Hours (`TimeLimitMenus.kt`) **only here** |
| Home row menus (`HomeRowDialogs.kt`) | Options of each Home row |
| Phone | Contextual Menu Bar (`MobileAppBar.kt`) |
| Setup wizard (`TvSetup`) | Writes frame rate matching for movies and for Live TV together |

## Stored names on one side only

**In the sharing list but without a row in Settings.** Most are not settings a person sets on a page:

- Made by use, or set where you use them: channel names, numbers, logos, favorite, hidden and sorted groups, backup links, On Demand groups and sorting, Calendar follows, multiview layout, last speed and subtitles, and everything marked "only here" above.
- Account details and lists: debrid keys, VPN profiles, plugins and their repositories, badge rules, My Themes, stream text templates.
- Theme parts: one row in Themes & Look writes several names (`settings_skin`, `sidebar_skin`, `quick_settings_skin` and the `phone_*` copies). Sidebar Style and the Glass rows do the same.
- The `ass_subtitle_*` names belong to the second set in Subtitle Appearance, drawn by the same rows.
- `live/developer_tools`, `layout_settings/continue_watching_pinned` and `trakt_settings/show_unaired_next_up`, `next_up_from_furthest_episode`: older or secondary copies; the last two are not read by the app (the `layout_settings` ones are).
- **Kept on purpose** in `hiddenKeys`. None of these is proposed for deletion. `live/guide_info_background` ("Darkness") is also in that list although it is a live setting with a row. Worth a look in Part B.

**Read by the app, but no row anywhere:** `confirm_exit_enabled` (press Back twice to leave), `torrent/enable_upload`, `tunneled_surface_fill`, `layout_settings/hide_calendar`, `libass_render_type`, `live/home_row_limit`, `buffer_mb` of older network folders. They keep working for people who set them in the past.

**With a row but not in the sharing list:** `scripts/synced_settings_baseline.txt` lists them. Most sync through a store of their own (Launcher, nuTube, Music, Discover, Sports, VPN); "Synced" says so. The ones that stay on the device are about that device: VPN and decoder choices, webhook address, phone notifications, volume buttons. "own list" in the Synced column means the script could not tell.

## Settings nothing acts on

Searched twice, by stored name and by every property that reads it.

| Stored name | What was found | Row today |
|---|---|---|
| `layout_settings/memory_only_vertical_scroll` | read by nothing | none |
| `live/modern_motion`, `live/modern_card_gradient` | only copied at start-up | none |
| `modern_interface` | ignored | none |
| `player_settings/enable_http2`, `subtitle_organization_mode` | only written into issue reports | none |
| `live/recent_in_panel`, `live/home_row_above_cw` | read by nothing | none |
| Account Tab, Sync Code Features | read by nothing | yes, on the Debug page of debug builds (C-27) |

No row in a normal build does nothing at all.

## Settings that depend on another

| Setting | Needs | Does the page show it? |
|---|---|---|
| Mute the Home Preview, Home Preview Timeout | Keep Live TV Playing on Home or Preview Channels on Home | No (C-21) |
| Play Last Channel in the Preview, OK Opens Full Screen | the Preview Window | No (C-21) |
| Let Auto-Play Pick On Demand | the On Demand tab being first | No (C-05) |
| Return to Profile Picker (both rows) | Remember Last Profile off | No, and that row is on another page (C-08) |
| Detailed Rows; Two-Line Channel Names | Show Channel Names; not Detailed Rows | No (C-13) |
| Clock Position, Size, Opacity, Background | Show Clock on Always | Yes, hidden (C-15) |
| Rewind Anytime | Pause and Rewind Live TV | Yes, hidden (C-14) |
| Fallback to Next Matching Source | not Manual, no external player, engine switch off | Partly (C-12) |
| Fallback When Binge Group Fails | next episode autoplay, and Manual | Yes, hidden |
| DNS | no VPN connected | No (C-09) |
| Fast Channel Changes | Rewind Anytime off | Yes, in its text |

## Pairs that change the same thing

- Home's Clock and Live TV's 24-Hour Clock (C-02).
- Live TV Row on the Home Screen, in Live TV and in Home Content: the same eight rows twice (C-04).
- Channel Order (backups), in Live TV and in Sports: the same setting twice (C-06).
- Frame Rate and Resolution Matching, for movies and for Live TV: same choices, separate values (C-22, C-29).
- The 23 quality rules: once for picking a source, once for the debrid list. Same rows, separate values (C-10).
- Essential and Advanced mode: the same stored values under other names (C-25).

## Combinations that contradict each other

- Auto-switch Engine and Fallback to Next Source both on: the engine switch wins and the next source is never tried (C-12).
- Buffer Size "None" with Adaptive Live TV Buffer: the adaptive one aims for 20 seconds, which "None" never reaches (C-31).
- Play Last Channel in the Preview and Start in Full Screen both on: full screen wins the first time after the app starts, the preview after that. Not a fault, but neither row says so.

