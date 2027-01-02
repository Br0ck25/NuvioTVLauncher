package com.nuvio.tv.ui.screens.settings

import androidx.annotation.StringRes
import com.nuvio.tv.R
import com.nuvio.vpn.android.R as VpnR

/** Its results open the Search Results page ([SearchResultsSettingsScreen]), over Settings. */
internal const val SEARCH_RESULTS_PAGE = "search_results"

/** Entries point to existing settings rows and reuse their labels and descriptions. */
internal fun settingsSearchCatalogue(
    categories: Map<SettingsCategory, String>,
    essentialMode: Boolean,
    phone: Boolean = false,
    /** Off: Settings > Discover shows its rows on Home ([discoverRows]) and ratings only. */
    discoverOn: Boolean = true,
    discoverRows: Boolean = discoverOn,
    string: (Int) -> String,
): List<SettingsSearchResult> = buildList {
    categories.forEach { (category, title) ->
        add(SettingsSearchResult(category, title, ""))
    }

    val pages = SettingsSearchPages(categories, phone, string) { add(it) }

    fun group(category: SettingsCategory, section: String? = null, label: String? = null, items: SettingsSearchGroup.() -> Unit) =
        pages.group(category, section, label, items = items)

    fun live(category: SettingsCategory, page: LiveTvPage, key: String, items: SettingsSearchGroup.() -> Unit) =
        pages.group(category, key, page.tab.takeIf { it != 0 }?.let(string), page, items = items)

    /** [part]: a heading inside the section. */
    fun playback(section: PlaybackSection, @StringRes part: Int? = null, items: SettingsSearchGroup.() -> Unit) =
        group(SettingsCategory.PLAYBACK, section.name, listOfNotNull(section.title, part).joinToString(" › ", transform = string), items)

    val upright = com.nuvio.tv.mobile.MobileMode.scaffoldShown
    val pieces = LookPiece.shown(upright, essentialMode)

    /** A piece of Themes & Look, whose page a result opens. */
    fun look(piece: LookPiece, items: SettingsSearchGroup.() -> Unit) {
        if (piece in pieces) group(SettingsCategory.APPEARANCE, piece.name, string(piece.titleFor(upright)), items = items)
    }

    fun layout(section: LayoutSection, items: SettingsSearchGroup.() -> Unit) =
        group(SettingsCategory.LAYOUT, section.name, string(section.title), items = items)

    // Account & Profiles: each section opens when a result in it is picked.
    group(SettingsCategory.SHARING, SharingSections.PROFILES, string(R.string.sharing_section_profiles)) {
        row(R.string.profile_manage_button, R.string.sharing_manage_profiles_summary)
        row(R.string.sharing_copy_title, R.string.sharing_copy_row_summary)
        row(R.string.profile_idle_title, R.string.profile_idle_subtitle)
        row(R.string.profile_standby_title, R.string.profile_standby_subtitle)
        row(R.string.private_pin_title, R.string.private_pin_subtitle)
    }
    group(SettingsCategory.SHARING, SharingSections.SYNC, string(R.string.sharing_group_sync)) {
        row(R.string.iptv_settings_connect_google_drive, R.string.iptv_settings_keeps_your_live_tv_setup_the_same_on)
        row(R.string.iptv_settings_turn_on, R.string.iptv_settings_save_this_tv_s_setup_and_keep_every)
        row(R.string.setup_vault_add, R.string.setup_vault_add_note, or = R.string.iptv_settings_turn_on)
        row(R.string.setup_vault_devices, R.string.setup_vault_devices_note, or = R.string.iptv_settings_turn_on)
        row(R.string.setup_vault_turn_off, R.string.setup_vault_turn_off_note, or = R.string.iptv_settings_turn_on)
        row(R.string.iptv_settings_sync_now, R.string.iptv_settings_changes_also_sync_by_themselves_a_few_seconds)
        row(R.string.iptv_settings_restore_earlier_copy, R.string.iptv_settings_go_back_to_the_copy_saved_before_the)
        row(R.string.sharing_drive_disconnect, R.string.iptv_settings_stop_syncing_on_this_tv_your_backup_stays)
        row(R.string.iptv_settings_delete_saved_setup, R.string.iptv_settings_remove_the_saved_copy_and_stop_syncing)
    }
    group(SettingsCategory.SHARING, SharingSections.BACKUPS, string(R.string.sharing_section_backups)) {
        row(R.string.iptv_backup_save_on_tv, R.string.iptv_backup_save_on_tv_description)
        row(R.string.iptv_backup_restore_on_tv, R.string.iptv_backup_restore_on_tv_description)
        if (!phone) row(R.string.iptv_backup_with_phone, R.string.iptv_backup_with_phone_description)
    }
    group(SettingsCategory.SHARING, SharingSections.CHOICES, string(R.string.sharing_section_choices)) {
        row(R.string.sharing_section_choices, R.string.sharing_section_choices_summary)
        under(R.string.sharing_section_choices) {
            row(R.string.sharing_use_for)
            row(R.string.sharing_sync_devices, R.string.sharing_sync_note)
        }
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.MAIN, "sources") {
        if (!com.nuvio.tv.mobile.MobileMode.phoneDevice) row(R.string.iptv_settings_add_from_your_phone, R.string.iptv_settings_scan_a_qr_code_then_paste_your_playlist)
        row(R.string.iptv_settings_add_m3u_playlist, R.string.iptv_settings_a_channel_list_from_the_m3u_link_your)
        row(R.string.iptv_settings_add_xtream_codes_login, R.string.iptv_settings_sign_in_with_the_server_username_and_password)
        row(R.string.iptv_settings_add_stalker_ministra_portal, R.string.iptv_settings_use_the_portal_url_and_mac_address_supplied)
        row(R.string.iptv_addon_add_title, R.string.iptv_addon_add_subtitle)
        row(R.string.iptv_settings_add_epg_source, R.string.iptv_settings_extra_tv_listings_from_an_xmltv_link_ending)
        row(R.string.iptv_settings_update_everything_now, R.string.iptv_settings_downloads_the_latest_channels_and_listings_instead_of)
        row(R.string.iptv_settings_check_playlists_for_updates_every, R.string.iptv_settings_how_often_channel_lists_are_downloaded_again_from)
        row(R.string.iptv_settings_check_guides_for_updates_every, R.string.iptv_settings_how_often_tv_listings_are_downloaded_again)
        row(R.string.iptv_settings_show_update_banners, R.string.iptv_settings_show_playlist_epg_and_on_demand_update_progress)
        row(R.string.iptv_settings_dns, R.string.iptv_settings_dns_subtitle)
        row(R.string.iptv_private_playlists_title, R.string.iptv_private_playlists_own_sub)
        row(R.string.live_sync_shortcut_title, R.string.live_sync_shortcut_opens)
        under(R.string.iptv_settings_add_m3u_playlist) {
            row(R.string.iptv_settings_sports_only, R.string.iptv_settings_sports_only_help)
            row(R.string.iptv_settings_use_https, R.string.iptv_settings_use_https_sub)
            row(R.string.iptv_settings_advanced_provider_settings, R.string.iptv_settings_only_enter_values_supplied_by_your_provider)
        }
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.MAIN, "channels") {
        row(R.string.iptv_settings_channel_name_cleanup, R.string.iptv_settings_words_to_take_off_the_start_or_end)
        row(R.string.iptv_settings_also_clean_group_names, R.string.iptv_settings_take_the_same_words_off_group_names_too)
        row(R.string.iptv_settings_clean_vod_group_names, R.string.iptv_settings_clean_vod_group_names_description)
        row(R.string.iptv_settings_hide_stray_entries, R.string.iptv_settings_hide_stray_entries_desc)
        row(R.string.iptv_settings_hidden_channels, R.string.iptv_settings_channels_you_hid_select_one_to_show_it)
        row(R.string.iptv_settings_hidden_groups, R.string.iptv_settings_groups_you_hid_select_one_to_show_it)
        row(R.string.iptv_settings_my_groups, R.string.iptv_settings_groups_you_created_select_one_to_delete_it)
        row(R.string.iptv_settings_auto_clean_channel_names, R.string.iptv_settings_auto_clean_channel_names_summary)
        row(R.string.iptv_settings_add_common_prefixes_suffixes, or = R.string.iptv_settings_channel_name_cleanup)
        row(R.string.live_tv_list_channels_title, R.string.live_tv_list_channels_desc)
        under(R.string.live_tv_list_channels_title) { row(R.string.live_tv_list_channel_new) }
        row(R.string.iptv_settings_clear_favorites, R.string.iptv_settings_removes_every_channel_from_favorites)
        row(R.string.iptv_settings_clear_recently_watched, R.string.iptv_settings_empties_the_recently_watched_group)
        row(R.string.iptv_settings_reset_channel_names_numbers, R.string.iptv_settings_puts_back_the_names_and_numbers_from_your)
        row(R.string.iptv_settings_reset_group_names_order, R.string.iptv_settings_puts_back_the_group_names_and_order_from)
        row(R.string.iptv_settings_reset_channel_order, R.string.iptv_settings_undoes_reorder_channels_in_every_group)
        row(R.string.iptv_settings_remove_copied_channels, R.string.iptv_settings_takes_out_every_channel_you_copied_into_another)
        row(R.string.iptv_settings_reset_epg_assignments, R.string.iptv_settings_channels_you_assigned_a_guide_to_go_back)
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.MAIN, "groups") {
        row(R.string.iptv_settings_show_favorites, R.string.iptv_settings_the_group_of_channels_you_ve_marked_as)
        row(R.string.iptv_settings_show_recently_watched, R.string.iptv_settings_the_group_of_channels_you_watched_last)
        row(R.string.iptv_settings_show_all_channels, R.string.iptv_settings_the_group_with_every_channel_in_it)
        row(R.string.iptv_settings_group_by_playlist, R.string.iptv_settings_with_more_than_one_playlist_each_playlist_s)
        row(R.string.iptv_settings_show_channel_counts, R.string.iptv_settings_the_number_of_channels_next_to_each_group)
        row(R.string.mui_set_group_icons, R.string.mui_set_group_icons_summary)
        row(R.string.iptv_settings_group_order, R.string.iptv_settings_how_the_group_list_is_sorted_your_order)
        row(R.string.iptv_group_duplicate_channels, R.string.iptv_group_duplicate_channels_hint)
        row(R.string.iptv_settings_channel_order, R.string.iptv_settings_how_channels_are_sorted_in_every_group_favorites)
        row(R.string.iptv_settings_number_channels_1_2_3_in_each_group, R.string.iptv_settings_replaces_the_playlist_s_numbers_with_each_channel)
    }
    live(SettingsCategory.ON_DEMAND, LiveTvPage.ON_DEMAND, "on_demand") {
        row(R.string.iptv_settings_update_movies_series_now)
        // Its own row for each playlist, named after it.
        row(R.string.settings_search_vod_playlists, R.string.iptv_settings_not_included_switch_on_to_import_this_provider, or = R.string.iptv_settings_update_movies_series_now)
        row(R.string.iptv_settings_show_hidden_categories, R.string.iptv_settings_brings_back_every_on_demand_category_you_hid)
        row(R.string.iptv_settings_default_sort_order, R.string.iptv_settings_how_each_group_is_sorted_unless_you_pick)
        row(R.string.iptv_settings_merge_duplicates, R.string.iptv_settings_shows_each_movie_or_series_once_even_when)
        row(R.string.iptv_settings_hide_non_english_titles, R.string.iptv_settings_hide_non_english_titles_sub)
        row(R.string.iptv_settings_play_straight_from_my_provider, R.string.iptv_settings_play_on_a_title_opened_from_on_demand)
        row(R.string.iptv_settings_use_posters_from_my_addons, R.string.iptv_settings_your_addons_posters_where_they_have_the_title)
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.PLAYBACK, "watching") {
        row(R.string.iptv_settings_open_live_tv_on, R.string.iptv_settings_open_live_tv_on_summary)
        row(R.string.mui_set_open_tab, R.string.mui_set_open_tab_summary)
        row(R.string.iptv_settings_play_last_channel_in_the_preview, R.string.iptv_settings_opening_live_tv_starts_the_channel_you_watched)
        row(R.string.iptv_settings_start_in_full_screen, R.string.iptv_settings_the_first_time_you_open_live_tv_after)
        row(R.string.home_live_keep, R.string.home_live_keep_hint)
        row(R.string.home_live_rows, R.string.home_live_rows_hint)
        row(R.string.home_live_mute, R.string.home_live_mute_hint)
        row(R.string.home_live_timeout, R.string.home_live_timeout_hint)
        row(R.string.iptv_settings_simple_live_tv, R.string.iptv_settings_simple_live_tv_description)
        row(R.string.iptv_settings_ok_opens_full_screen, R.string.iptv_settings_ok_on_a_show_goes_straight_to_full)
        row(R.string.iptv_settings_land_on_channel_names_like_a_cable_box, R.string.iptv_settings_picking_a_group_lands_on_the_channel_names)
        row(R.string.iptv_settings_groups_on_hold_left, R.string.iptv_settings_groups_on_hold_left_hint)
        row(R.string.iptv_settings_overlay_mode, R.string.iptv_settings_left_while_watching_shows_channels_and_schedules_over)
        row(R.string.iptv_settings_overlay_keep_list_open_when_changing_channel, R.string.iptv_settings_ok_on_another_channel_switches_to_it_and)
        row(R.string.iptv_settings_overlay_show_schedule_and_details_beside_the_list, R.string.iptv_settings_the_highlighted_channel_s_upcoming_shows_and_what)
        row(R.string.iptv_settings_channel_up_down_moves_within, R.string.iptv_settings_which_channels_up_and_down_or_ch_and)
        row(R.string.iptv_settings_channel_surfing_browse_before_switching, R.string.iptv_settings_up_down_and_ch_ch_show_what_s)
        row(R.string.iptv_settings_reverse_channel_up_down, R.string.iptv_settings_up_goes_to_the_previous_channel_instead_of)
        row(R.string.iptv_settings_quick_channels, R.string.iptv_settings_shortcuts_under_the_play_bar_press_ok_while)
        under(R.string.iptv_settings_quick_channels) {
            row(R.string.iptv_quick_channels_show)
            row(R.string.iptv_quick_channels_opens_on, R.string.iptv_quick_channels_opens_on_hint)
            row(R.string.iptv_quick_channels_add_group, R.string.iptv_quick_channels_add_group_hint)
        }
        row(R.string.iptv_backup_order_title, R.string.iptv_backup_order_row_subtitle)
        under(R.string.iptv_backup_order_title) {
            row(R.string.iptv_backup_order_group_by, R.string.iptv_backup_order_group_by_hint)
            row(R.string.iptv_backup_order_add_group)
            row(R.string.iptv_backup_order_reset)
        }
        row(R.string.live_tv_channels_ahead)
        row(R.string.iptv_settings_info_bar_stays_for, R.string.iptv_settings_how_long_the_show_info_stays_on_screen)
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.PLAYBACK, "picture") {
        row(R.string.iptv_settings_show_clock, R.string.iptv_settings_a_clock_in_the_corner_while_you_watch)
        under(R.string.iptv_settings_show_clock) {
            row(R.string.iptv_settings_clock_position, R.string.iptv_settings_which_corner_of_the_screen)
            row(R.string.iptv_settings_clock_size, R.string.iptv_settings_how_big_the_time_is)
            row(R.string.iptv_settings_clock_opacity, R.string.iptv_settings_lower_is_more_see_through_so_it_doesn)
            row(R.string.iptv_settings_clock_background, R.string.iptv_settings_a_soft_dark_box_behind_the_time_so)
        }
        row(R.string.live_tv_subtitle_size)
        row(R.string.live_tv_subtitle_position)
        row(R.string.iptv_settings_captions_on_by_default, R.string.iptv_settings_turns_captions_on_when_a_channel_has_them)
        row(R.string.iptv_audio_sync_settings, R.string.iptv_audio_sync_settings_hint)
        row(R.string.iptv_settings_audio_passthrough, R.string.iptv_settings_sends_dolby_audio_untouched_to_your_tv_or)
        if (!com.nuvio.tv.mobile.MobileMode.phoneDevice) row(R.string.iptv_settings_match_frame_rate, R.string.iptv_settings_switches_the_tv_to_the_video_s_frame)
        row(R.string.iptv_settings_pause_and_rewind_live_tv, R.string.iptv_settings_on_channels_without_catch_up_pausing_records_the)
        under(R.string.iptv_settings_pause_and_rewind_live_tv) {
            row(R.string.iptv_settings_rewind_anytime, R.string.iptv_settings_full_screen_channels_keep_a_rolling_recording_so)
            row(R.string.iptv_settings_keep_up_to, R.string.iptv_settings_how_far_back_you_can_go_saved_to)
        }
        row(R.string.iptv_settings_faster_catch_up_skipping, R.string.iptv_settings_saves_a_replay_to_the_device_while_you)
        row(R.string.iptv_settings_prefer_hls_for_catch_up, R.string.iptv_settings_asks_xtream_providers_for_replays_in_hls_m3u8)
        row(R.string.iptv_settings_buffer_size, R.string.iptv_settings_larger_rides_out_a_slow_connection_or_provider)
        row(R.string.iptv_settings_adaptive_live_buffer, R.string.iptv_settings_adaptive_live_buffer_description)
        row(R.string.iptv_settings_reconnect_automatically, R.string.iptv_settings_tries_the_stream_again_by_itself_if_it)
        row(R.string.iptv_settings_switch_to_a_backup_channel, R.string.iptv_settings_backup_channel_description)
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.GUIDE, "listings") {
        row(R.string.iptv_settings_days_ahead, R.string.iptv_settings_how_far_into_the_future_the_guide_keeps)
        row(R.string.iptv_settings_past_shows_kept, R.string.iptv_settings_how_far_back_the_guide_keeps_shows_for)
        row(R.string.iptv_settings_clear_posters_and_show_info, R.string.iptv_settings_forgets_the_posters_and_show_info_found_for)
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.INTEGRATION, "nuvio") {
        row(R.string.iptv_settings_live_tv_row_on_the_home_screen, R.string.iptv_settings_for_this_profile_tucked_above_your_top_row)
        under(R.string.iptv_settings_live_tv_row_on_the_home_screen) {
            liveRow()
            row(R.string.iptv_settings_hide_channels_with_no_listings, R.string.iptv_settings_leaves_out_channels_showing_only_programming_or_no)
        }
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.INTEGRATION, "streams") {
        row(R.string.on_demand_first, R.string.on_demand_first_sub)
        row(R.string.iptv_settings_on_demand_in_streams, R.string.iptv_settings_your_provider_s_copy_offered_with_your_addon)
        row(R.string.iptv_settings_on_demand_tab_position, R.string.iptv_settings_where_its_tab_goes_in_the_stream_list)
        row(R.string.iptv_settings_let_auto_play_pick_on_demand, R.string.iptv_settings_only_when_its_tab_is_first_and_auto)
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.MAIN, "parental") {
        row(R.string.iptv_settings_set_a_pin, R.string.iptv_settings_turns_parental_controls_on, or = R.string.iptv_settings_change_pin)
        under(R.string.iptv_settings_set_a_pin) {
            row(R.string.iptv_settings_change_pin)
            row(R.string.iptv_settings_lock_adult_content_automatically, R.string.iptv_settings_locks_groups_and_categories_with_names_like_adult)
            row(R.string.iptv_settings_lock_playlist_logins, R.string.iptv_settings_lock_playlist_logins_description)
            row(R.string.iptv_settings_turn_off_parental_controls, R.string.iptv_settings_removes_the_pin_your_locked_groups_are_remembered)
        }
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.GUIDE, "reminders") {
        row(R.string.iptv_settings_upcoming_reminders, R.string.iptv_settings_set_from_a_show_s_info_in_the)
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.RECORDINGS, "recordings") {
        row(R.string.iptv_settings_own_recording_folder, R.string.iptv_settings_own_recording_folder_note)
        row(R.string.iptv_settings_save_recordings_to)
        row(R.string.iptv_settings_network_folder, R.string.iptv_settings_network_folder_row_subtitle, or = R.string.iptv_storage_network_folder_own)
        under(R.string.iptv_settings_network_folder) {
            row(R.string.iptv_network_location, R.string.iptv_network_location_description)
            row(R.string.iptv_network_find, R.string.iptv_network_find_row_subtitle)
        }
        under(R.string.iptv_settings_save_recordings_to) {
            row(R.string.iptv_settings_network_space, R.string.iptv_settings_network_space_subtitle)
            row(R.string.iptv_settings_drive_not_listed, R.string.iptv_place_footer)
        }
        row(R.string.iptv_settings_delete_recordings_after, R.string.iptv_settings_delete_recordings_after_on)
        row(R.string.iptv_settings_skip_commercials, R.string.iptv_settings_skip_commercials_summary)
        row(R.string.iptv_dvr_detect, R.string.iptv_dvr_detect_summary)
        row(R.string.iptv_dvr_auto_skip, R.string.iptv_dvr_auto_skip_summary)
        row(R.string.iptv_settings_start_recording_early, R.string.iptv_settings_starts_this_long_before_the_show_in_case)
        row(R.string.iptv_settings_keep_recording_after, R.string.iptv_settings_keeps_going_this_long_after_the_show_in)
        row(R.string.iptv_settings_when_storage_runs_low)
        row(R.string.iptv_recording_optimization, R.string.iptv_recording_optimization_note)
    }
    live(SettingsCategory.LIVE_TV, LiveTvPage.MAIN, "help") {
        row(R.string.iptv_settings_crash_report, R.string.iptv_settings_the_last_time_the_app_crashed_froze_or)
        row(R.string.iptv_settings_start_up_report, R.string.iptv_settings_what_live_tv_did_while_loading_this_time)
    }
    // The page's first setting, so opening the page lands on it.
    categories[SettingsCategory.APPEARANCE]?.let {
        add(SettingsSearchResult(SettingsCategory.APPEARANCE, string(R.string.appearance_color_theme), it, string(R.string.appearance_color_theme_subtitle)))
    }
    group(SettingsCategory.APPEARANCE) {
        row(R.string.appearance_launcher_theme)
        row(R.string.my_themes_add, R.string.my_themes_about)
        row(R.string.look_one_theme, or = R.string.my_themes_add) // Only there once a page has its own theme
        // A result shows its breadcrumb: the words after a row's own are what it was called before.
        row(string(R.string.look_black_background), string(R.string.appearance_amoled_mode_subtitle) + " Black Background, AMOLED Mode, Pure Black Surfaces")
        if (com.nuvio.tv.mobile.MobileMode.phoneDevice) row(R.string.look_same_as_tv, R.string.look_same_as_tv_sub)
    }
    look(LookPiece.SIDEBAR) {
        if (!phone) row(string(R.string.layout_modern_sidebar), string(R.string.look_modern) + " " + string(R.string.theme_classic))
        row(string(R.string.look_theme), string(R.string.layout_modern_sidebar_blur) + " Sidebar Glass, Dark Glass, Light Glass")
        if (!phone) { // The modern sidebar has the one, Classic the other
            row(string(R.string.look_hide_pill), string(R.string.look_hide_pill_sub) + " Hide Floating Pill", or = string(R.string.look_hide_until_opened))
            row(string(R.string.look_hide_until_opened), string(R.string.look_hide_until_opened_sub) + " Hide Until Opened, Collapse Sidebar", or = string(R.string.look_hide_pill))
        }
        if (!phone) row(R.string.side_menu_logo, R.string.side_menu_logo_desc)
        row(string(R.string.look_divider_lines), string(R.string.look_divider_lines_sub) + " Line Above Live TV, Line Above nuTube")
    }
    look(LookPiece.MENU_BAR) {
        row(string(R.string.phone_bar_style), "Bottom Bar Style, Adaptive, Always Expanded, Always Compact, Classic")
        row(R.string.look_theme)
        row(R.string.phone_app_bar, R.string.phone_app_bar_sub)
    }
    look(LookPiece.QUICK_SETTINGS) {
        row(R.string.look_theme)
        row(R.string.launcher_settings_top_bar_order)
        row(R.string.launcher_settings_hidden_tiles, R.string.launcher_settings_hidden_tiles_desc)
    }
    look(LookPiece.HOME) {
        row(string(R.string.layout_section_home), listOf(R.string.layout_modern, R.string.layout_grid, R.string.layout_classic).joinToString(" ", transform = string))
        row(R.string.layout_hero_landing, R.string.layout_hero_landing_sub, or = R.string.layout_section_home)
        row(R.string.layout_hero_landing_centred_row, R.string.layout_hero_landing_centred_row_sub, or = R.string.layout_hero_landing)
        row(R.string.layout_fullscreen_hero_backdrop, R.string.layout_fullscreen_hero_backdrop_sub)
        if (!com.nuvio.tv.mobile.MobileMode.phoneDevice && !com.nuvio.tv.mobile.MobileMode.scaffoldShown) row(R.string.layout_background_mode, R.string.layout_background_mode_sub)
        row(R.string.layout_classic_focus_gradient, R.string.layout_classic_focus_gradient_sub)
        row(R.string.layout_show_hero, R.string.layout_show_hero_sub)
        row(R.string.layout_addon_name, R.string.layout_addon_name_sub)
        row(R.string.layout_catalog_type, R.string.layout_catalog_type_sub)
        row(R.string.layout_overall_ratings)
    }
    look(LookPiece.POSTERS) {
        row(R.string.layout_card_width)
        row(R.string.layout_card_radius)
        row(R.string.layout_landscape_posters, R.string.layout_landscape_posters_sub)
        row(R.string.layout_always_show_landscape_clearlogo, R.string.layout_always_show_landscape_clearlogo_sub)
        row(R.string.layout_show_library_badge, R.string.layout_show_library_badge_sub)
        row(R.string.layout_poster_labels, R.string.layout_modern_poster_labels_sub)
        row(R.string.layout_expand_poster, R.string.layout_expand_poster_sub)
        row(R.string.nutube_card_size, R.string.nutube_card_size_desc)
        if (!com.nuvio.tv.mobile.MobileMode.phoneDevice) under(R.string.layout_expand_poster) { row(R.string.layout_expand_delay, R.string.layout_expand_delay_sub) }
        row(R.string.sharing_f_profile_layout_settings_continue_watching_card_style)
        row(string(R.string.page_cards_page), string(R.string.page_cards_title))
        row(string(R.string.settings_card_depth_enabled), string(R.string.settings_card_depth_description) + " " + string(R.string.settings_card_depth_title))
        under(R.string.settings_card_depth_enabled) {
            row(R.string.settings_card_depth_edge_value)
            row(R.string.settings_card_depth_sheen_value)
            row(R.string.settings_card_depth_coverage_value)
            row(R.string.settings_card_depth_surface_posters, R.string.settings_card_depth_title)
            row(R.string.settings_card_depth_surface_continue_watching, R.string.settings_card_depth_title)
            row(R.string.settings_card_depth_surface_episodes, R.string.settings_card_depth_title)
            row(R.string.settings_card_depth_surface_cast, R.string.settings_card_depth_title)
            row(R.string.settings_card_depth_surface_trailers, R.string.settings_card_depth_title)
        }
        // The screens it is for show once a link is set.
        row(
            string(R.string.layout_custom_poster_title),
            string(R.string.layout_custom_poster_description) + " " + string(R.string.sharing_f_profile_layout_settings_custom_poster_enabled_screens),
            or = string(R.string.layout_custom_poster_qr)
        )
    }
    look(LookPiece.TITLE_PAGES) {
        if (!com.nuvio.tv.mobile.MobileMode.scaffoldShown) row(R.string.layout_background_mode, R.string.layout_background_mode_sub)
        row(R.string.layout_episode_options_overlay, R.string.layout_episode_options_overlay_sub)
        row(R.string.layout_season_posters, R.string.layout_season_posters_sub)
        row(R.string.layout_blur_unwatched, R.string.layout_blur_unwatched_sub)
        row(R.string.layout_episode_ratings, R.string.layout_episode_ratings_sub)
        row(R.string.settings_stream_size_badges_title, R.string.settings_stream_size_badges_description)
        row(R.string.settings_stream_badge_position_title)
        row(R.string.settings_stream_badge_urls_title)
        row(R.string.settings_stream_badges_in_player_title, R.string.settings_stream_badges_in_player_description)
        row(R.string.settings_stream_player_badges_title)
        row(R.string.settings_stream_addon_logo_title, R.string.settings_stream_addon_logo_description)
    }
    look(LookPiece.APPS) {
        row(R.string.launcher_settings_tile_style, R.string.launcher_settings_tile_style_desc)
        row(R.string.launcher_settings_menu_tile_style, R.string.launcher_settings_menu_tile_style_desc)
        row(R.string.launcher_settings_app_names, R.string.launcher_settings_app_names_desc)
        row(R.string.launcher_settings_row_size, R.string.launcher_settings_row_size_desc)
        row(R.string.launcher_settings_row_orientation, R.string.launcher_settings_row_orientation_desc)
        row(R.string.launcher_settings_app_background)
        row(R.string.launcher_settings_wallpaper, R.string.launcher_settings_wallpaper_desc)
        row(R.string.appearance_icon_pack_row_title, R.string.launcher_settings_icon_pack_desc)
    }
    look(LookPiece.SETTINGS) {
        row(R.string.appearance_settings_theme, R.string.appearance_settings_theme_subtitle)
        if (!upright) row(R.string.appearance_settings_style, R.string.appearance_settings_style_subtitle)
    }
    look(LookPiece.LIVE_TV) {
        row(R.string.iptv_settings_guide_sports_background, R.string.iptv_settings_the_backdrop_behind_the_tv_guide_and_the)
        row(R.string.iptv_guide_gear_guide_darkness)
        row(R.string.iptv_settings_play_bar_background, R.string.iptv_settings_how_dark_the_play_bar_is_standard_or)
        if (!upright) row(R.string.iptv_settings_card_shape, R.string.iptv_settings_match_your_launcher_s_row_wide_for_google)
        if (!upright) row(R.string.iptv_settings_show_info_panel, R.string.iptv_settings_the_panel_with_the_highlighted_show_s_poster)
        row(R.string.iptv_settings_show_preview_window, R.string.iptv_settings_the_small_video_of_the_highlighted_channel_in)
        row(R.string.iptv_settings_modern_size, R.string.iptv_settings_modern_size_summary)
        row(R.string.iptv_settings_modern_full_bar, R.string.iptv_settings_modern_full_bar_summary)
        if (!upright) row(R.string.iptv_settings_modern_flags, R.string.iptv_settings_modern_flags_summary)
        if (!upright) row(R.string.iptv_settings_smaller_info_panel_preview, R.string.iptv_settings_shrinks_the_top_of_the_guide_to_about)
        row(R.string.iptv_settings_show_posters, R.string.iptv_settings_posters_for_what_s_on_from_your_addons)
        if (!upright) row(R.string.iptv_settings_show_playlist_name_in_info_panel, R.string.iptv_settings_which_playlist_the_highlighted_channel_comes_from)
        if (!upright) row(R.string.iptv_settings_show_channel_name_logo, R.string.iptv_settings_the_channel_line_at_the_top_of_the)
        if (!upright) row(R.string.iptv_settings_show_live_catch_up_tags, R.string.iptv_settings_the_small_tags_beside_the_channel_name)
        if (!upright) row(R.string.iptv_settings_show_title, R.string.iptv_settings_the_big_show_title)
        if (!upright) row(R.string.iptv_settings_show_start_end_time, R.string.iptv_settings_like_8_00_pm_9_00_pm)
        if (!upright) row(R.string.iptv_settings_show_time_left, R.string.iptv_settings_like_25_min_left)
        if (!upright) row(R.string.iptv_settings_show_category, R.string.iptv_settings_like_drama_or_sports)
        if (!upright) row(R.string.iptv_settings_show_progress_bar, R.string.iptv_settings_how_far_into_the_show_you_are)
        if (!upright) row(R.string.iptv_settings_show_description, R.string.iptv_settings_the_text_about_the_show)
        if (!upright) row(R.string.mui_disp_artwork, R.string.mui_disp_artwork_note)
        row(R.string.iptv_settings_show_channel_names, if (upright) R.string.mobile_live_names_sub else R.string.iptv_settings_off_just_numbers_and_logos_which_leaves_more)
        if (!upright) row(R.string.iptv_settings_two_line_channel_names, R.string.iptv_settings_two_line_channel_names_desc)
        if (!upright) row(R.string.iptv_settings_detailed_guide_rows, R.string.iptv_settings_detailed_guide_rows_desc)
        if (!upright) row(R.string.iptv_settings_show_channel_numbers, R.string.iptv_settings_the_number_in_front_of_each_channel)
        if (!upright) row(R.string.iptv_settings_show_channel_logos, R.string.iptv_settings_the_logo_in_front_of_each_channel_name)
        row(R.string.iptv_settings_outline_the_playing_channel, R.string.iptv_settings_a_red_outline_around_the_channel_you_re)
        row(R.string.iptv_settings_show_times_in_the_guide, R.string.iptv_settings_each_show_s_start_and_end_time_under)
        row(R.string.iptv_settings_show_episode_numbers, R.string.iptv_settings_episode_numbers_like_s2_e5_after_show_titles)
        row(R.string.iptv_settings_show_the_now_line, R.string.iptv_settings_the_line_that_marks_the_current_time_across)
        row(R.string.iptv_settings_quality_badges, R.string.iptv_settings_4k_fhd_hd_or_sd_next_to_channels)
        row(R.string.iptv_settings_frame_rate_on_the_info_bar, R.string.iptv_settings_shows_how_smooth_the_channel_is_25_30)
        row(R.string.iptv_settings_24_hour_clock, R.string.iptv_settings_times_like_20_30_instead_of_8_30)
    }
    look(LookPiece.PLAYER) {
        row(R.string.sub_appearance, R.string.sub_appearance_desc)
        under(R.string.sub_appearance) {
            row(R.string.sub_font)
            row(R.string.sub_size)
            row(R.string.sub_bold, R.string.sub_bold_sub)
            row(R.string.sub_text_color)
            row(R.string.subtitle_style_text_opacity)
            row(R.string.sub_bg_color)
            row(R.string.sub_bg_opacity)
            row(R.string.sub_bg_roundness)
            row(R.string.sub_outline, R.string.sub_outline_sub)
            row(R.string.sub_outline_color)
            row(R.string.sub_outline_width)
            row(R.string.sub_shadow, R.string.sub_shadow_desc)
            row(R.string.sub_shadow_opacity)
            row(R.string.sub_shadow_size)
            row(R.string.sub_vertical_offset)
        }
        row(R.string.sub_hdr_style, R.string.sub_hdr_style_sub)
        under(R.string.sub_hdr_style) {
            row(R.string.sub_hdr_text_color)
            row(R.string.sub_hdr_brightness)
        }
        row(R.string.sub_hdr_dim_player_controls, R.string.sub_hdr_dim_player_controls_sub)
        row(R.string.playback_loading_overlay, R.string.playback_loading_overlay_sub)
        row(R.string.playback_show_loading_status, R.string.playback_show_loading_status_sub)
        row(R.string.playback_pause_overlay, R.string.playback_pause_overlay_sub)
        row(R.string.playback_osd_clock, R.string.playback_show_clock_sub)
    }
    look(LookPiece.TEXT) {
        if (!upright) row(R.string.launcher_settings_interface_size, R.string.launcher_settings_interface_size_desc)
        if (!upright) row(R.string.launcher_settings_text_size, R.string.launcher_settings_text_size_desc)
        row(R.string.appearance_font, R.string.appearance_font_subtitle)
    }
    look(LookPiece.APP_ICON) { row(R.string.appearance_app_icon_and_banner, R.string.appearance_app_icon_and_banner_subtitle) }
    look(LookPiece.SCREENSAVER) {
        row(R.string.ambient_mode_title, R.string.ambient_mode_enabled_subtitle)
        row(R.string.ambient_mode_music_title, R.string.ambient_mode_music_subtitle)
        row(R.string.ambient_mode_timeout, R.string.ambient_mode_timeout_subtitle)
        row(R.string.ambient_mode_source, R.string.ambient_mode_source_subtitle)
        row(R.string.ambient_mode_album, R.string.ambient_mode_album_subtitle)
        row(R.string.ambient_mode_catalogs, R.string.ambient_mode_catalogs_subtitle)
        row(R.string.ambient_allow_tv_sleep, R.string.ambient_allow_tv_sleep_subtitle)
        row(R.string.ambient_slide_duration, R.string.ambient_slide_duration_subtitle)
        if (!upright) row(R.string.launcher_settings_ambient_info, R.string.launcher_settings_ambient_info_desc, or = R.string.ambient_mode_title)
        row(R.string.ambient_artwork_from, R.string.ambient_artwork_from_subtitle)
    }
    pages.launcher()
    pages.contentAndAddons(essentialMode)
    pages.integrations()
    if (discoverOn) group(SettingsCategory.DISCOVER) {
        row(R.string.discover_your_taste, R.string.discover_your_taste_sub)
        // Both rows change with having a key for Ask.
        row(R.string.discover_question_settings_change, R.string.discover_question_settings_sub, or = R.string.discover_question_settings_add)
        row(R.string.discover_question_settings_add, R.string.discover_question_settings_sub, or = R.string.discover_question_settings_change)
        row(R.string.discover_picks_words_title, R.string.discover_picks_words_row_sub, or = R.string.discover_question_settings_add)
        row(R.string.discover_ai_limit_title, R.string.discover_ai_limit_sub, or = R.string.discover_question_settings_add)
        row(R.string.discover_picks_quick_title, R.string.discover_picks_quick_row_sub)
        row(R.string.discover_country_setting, R.string.discover_country_setting_sub)
    }
    if (discoverRows) group(SettingsCategory.DISCOVER) {
        row(R.string.discover_row_picked, R.string.discover_row_picked_sub)
        row(R.string.discover_row_genre, R.string.discover_row_genre_sub)
        row(R.string.discover_row_because, R.string.discover_row_because_sub)
        row(R.string.discover_row_gems, R.string.discover_row_gems_sub)
        row(R.string.discover_row_tiles, R.string.discover_row_tiles_sub)
        row(R.string.discover_row_mixes, R.string.discover_row_mixes_sub)
        row(R.string.discover_leave_out, R.string.discover_leave_out_sub)
        row(R.string.discover_leave_out_languages, R.string.discover_leave_out_languages_sub)
    }
    group(SettingsCategory.DISCOVER) {
        row(R.string.discover_ratings_enabled, R.string.discover_ratings_enabled_sub)
        under(R.string.discover_ratings_enabled) {
            if (discoverOn) row(R.string.discover_ask_enabled, R.string.discover_ask_enabled_sub)
            row(R.string.discover_send_ratings, R.string.discover_send_ratings_sub)
            row(R.string.discover_use_ratings, R.string.discover_use_ratings_sub)
            row(R.string.discover_your_thumbs)
        }
    }
    group(SettingsCategory.VPN) {
        row(VpnR.string.vpn_wireguard_title, VpnR.string.vpn_wireguard_detail)
        row(VpnR.string.vpn_openvpn_title, VpnR.string.vpn_openvpn_detail)
        if (!phone) row(R.string.vpn_phone_add, R.string.vpn_phone_add_detail)
        row(string(VpnR.string.vpn_scope_title), listOf(R.string.vpn_scope_live_tv, R.string.vpn_scope_live_tv_detail, VpnR.string.vpn_scope_http, VpnR.string.vpn_scope_http_https, VpnR.string.vpn_scope_app).joinToString(" ", transform = string))
        row(R.string.vpn_iptv_outside, R.string.vpn_iptv_outside_detail, or = VpnR.string.vpn_scope_title)
        row(VpnR.string.vpn_apply_title)
        row(VpnR.string.vpn_allow_lan, VpnR.string.vpn_allow_lan_detail)
    }
    group(SettingsCategory.SPORTS) {
        row(R.string.sportsui_settings_channel_checks, R.string.sportsui_settings_checks_channel_availability_resolution_and_fps)
        row(R.string.sportsui_settings_teams_and_leagues_i_follow)
        row(R.string.sportsui_arrange_my_sports, R.string.sportsui_settings_the_order_of_your_teams_and_leagues_rows)
        row(string(R.string.iptv_sports_your_region), string(R.string.iptv_sports_your_region_hint) + " Your Region, Country")
        row(R.string.sportsui_sx_t_hide_scores, R.string.sportsui_sx_t_for_when_you_re_watching_on_catch_up_or)
        row(R.string.iptv_sports_score_delay, R.string.iptv_sports_score_delay_hint, or = R.string.sportsui_sx_t_hide_scores)
        row(R.string.mui_sports_card_design, R.string.mui_sports_card_design_hint)
        row(R.string.iptv_sports_spread, R.string.iptv_sports_spread_hint)
        row(R.string.sportsui_sx_t_score_on_the_info_bar, R.string.sportsui_sx_t_shows_the_live_score_on_live_tv_s_info)
        under(R.string.sportsui_sx_t_score_on_the_info_bar) { row(R.string.sportsui_sx_t_game_card_on_the_info_panel) }
        row(R.string.iptv_sports_include_hidden_groups)
        row(R.string.iptv_sports_autoplay, R.string.iptv_sports_autoplay_hint)
        under(R.string.iptv_sports_autoplay) { row(R.string.iptv_sports_autoplay_limit, R.string.iptv_sports_autoplay_limit_hint) }
        row(R.string.sportsui_settings_how_early, R.string.sportsui_settings_when_the_reminder_comes_up)
        row(R.string.sportsui_sx_t_pinned_scoreboards, R.string.sportsui_sx_t_pin_up_to_3_live_games_from_the_info)
        row(R.string.sportsui_sx_t_score_pop_ups_while_watching, R.string.sportsui_sx_t_when_the_game_you_re_watching_full_screen_scores)
        row(R.string.sportsui_sx_t_video_window_in_sports, R.string.sportsui_sx_t_games_play_in_a_window_on_the_sports_page)
        row(R.string.sportsui_sx_t_only_games_on_my_channels, R.string.sportsui_sx_t_leaves_out_games_none_of_your_channels_show_games)
        row(R.string.iptv_sports_best_channel_first, R.string.iptv_sports_best_channel_first_hint)
        row(R.string.sportsui_sx_t_remind_me_about_my_teams, R.string.sportsui_sx_t_a_message_before_your_teams_play_with_a_button)
        row(R.string.sportsui_sx_t_switch_to_the_game_automatically, R.string.sportsui_sx_t_when_a_reminder_goes_off_nuvio_switches_to_the)
        row(R.string.sportsui_sx_t_scoring_alerts_for_my_teams, R.string.sportsui_sx_t_a_small_card_in_the_corner_when_one_of)
        row(R.string.sportsui_settings_find_channels_again, R.string.sportsui_settings_looks_through_your_channels_and_guide_for_today)
        row(R.string.sportsui_settings_channels_from)
        row(R.string.sportsui_settings_preferred_channel_groups, R.string.sportsui_sx_groups_sub)
        row(R.string.sportsui_settings_your_channel_links, R.string.sportsui_settings_channels_you_picked_with_fix_channel_for_a)
        row(R.string.sportsui_settings_forget_my_channel_fixes, R.string.sportsui_settings_all_channels_you_picked_or_took_off_with)
        row(R.string.sportsui_sx_t_show_highlights, R.string.sportsui_sx_t_a_finished_game_s_page_lists_highlights_recaps_and)
        row(R.string.sportsui_sx_t_show_condensed_games, R.string.sportsui_sx_t_a_finished_game_s_page_lists_condensed_games_the)
    }
    // Both kinds of Playback page have the section, under the same name.
    group(SettingsCategory.PLAYBACK, PlaybackSection.DOWNLOADS.name, string(R.string.dls_title)) {
        row(R.string.dls_title, R.string.dls_subtitle)
        row(R.string.dls_show_download_buttons, R.string.dls_show_download_buttons_hint)
        row(R.string.dls_movies, R.string.dls_movies_hint)
        row(R.string.dls_videos, R.string.dls_videos_hint)
        row(R.string.dl_music_tab, R.string.dls_music_hint)
        row(R.string.dls_video_quality, R.string.dls_video_quality_hint)
        row(R.string.dls_song_quality, R.string.dls_song_quality_hint)
        row(R.string.dls_drive, R.string.dls_drive_hint)
    }
    pages.nuTube()
    group(SettingsCategory.MUSIC) {
        row(R.string.music_integrations_title, R.string.music_integrations_subtitle)
        row(R.string.music_settings_audio_quality)
        row(R.string.music_settings_autoplay, R.string.music_settings_detail_radio)
        row(R.string.music_settings_track_transition, R.string.music_settings_detail_gapless)
        row(R.string.music_settings_skip_silence, R.string.music_settings_detail_skip_silence)
        row(R.string.music_settings_playback_speed, R.string.music_settings_detail_lyrics_speed)
        row(R.string.music_settings_equalizer)
        row(R.string.radio_settings_country, R.string.radio_settings_country_sub)
        row(R.string.radio_scrobble_title, R.string.radio_scrobble_sub)
        row(R.string.music_settings_pin_library, R.string.music_settings_pin_library_detail)
        row(R.string.music_settings_sleep_timer, R.string.sleep_timer_desc)
    }
    pages.sidebar()
    group(SettingsCategory.NOTIFICATIONS) {
        row(R.string.alerts_allow, R.string.alerts_allow_sub)
        com.nuvio.tv.alerts.AlertKind.entries.forEach { row(it.title, it.detail) }
        row(R.string.alerts_channels, R.string.alerts_channels_sub)
        row(R.string.alerts_quiet, R.string.alerts_quiet_sub)
        under(R.string.alerts_quiet) {
            row(R.string.alerts_quiet_from)
            row(R.string.alerts_quiet_to)
        }
    }
    group(SettingsCategory.CALENDAR) {
        row(R.string.iptv_settings_new_episode_cards, R.string.iptv_settings_new_episode_cards_subtitle)
        row(R.string.iptv_settings_your_shows_in_upcoming_row, R.string.iptv_settings_your_shows_in_upcoming_row_subtitle)
        row(R.string.iptv_settings_games_for_teams_you_follow, R.string.iptv_settings_games_for_teams_you_follow_subtitle)
        row(R.string.iptv_settings_hide_spoilers, R.string.iptv_settings_hide_spoilers_subtitle)
        row(R.string.iptv_side_menu_opens_in, R.string.iptv_side_menu_the_list_by_day_a_week_or_a)
        row(R.string.iptv_side_menu_picking_an_episode_in_your_guide, R.string.iptv_side_menu_ok_on_an_episode_that_s_in_your)
        row(R.string.iptv_side_menu_saved_channels, R.string.iptv_side_menu_channels_you_told_the_calendar_to_use_for)
        row(R.string.iptv_settings_your_country, R.string.iptv_settings_your_country_subtitle)
        row(R.string.iptv_settings_airing_today_leave_out_news, R.string.iptv_settings_also_sports_and_panel_shows)
        row(R.string.iptv_settings_look_up_all_shows_again)
    }
    if (essentialMode) {
        group(SettingsCategory.PLAYBACK) {
            row(R.string.essential_stream_selection, R.string.essential_stream_selection_subtitle)
            row(R.string.essential_autoplay_next_episode, R.string.essential_autoplay_next_episode_subtitle)
            row(R.string.autoplay_post_play_recommendations, R.string.autoplay_post_play_recommendations_sub)
            row(R.string.essential_p2p_streams, R.string.essential_p2p_streams_subtitle)
            row(R.string.essential_subtitle_language, R.string.essential_subtitle_language_subtitle)
            row(R.string.sub_use_forced_subtitles, R.string.sub_use_forced_subtitles_desc)
            row(R.string.essential_audio_language, R.string.essential_audio_language_subtitle)
            row(R.string.audio_decoder_priority, R.string.audio_decoder_controls)
        }
    } else {
        playback(PlaybackSection.PLAYER) {
            row(R.string.playback_default_player)
            row(R.string.playback_internal_player_engine)
            row(R.string.playback_auto_switch_internal_player_on_error)
            row(R.string.playback_release_decoder_on_background, R.string.playback_release_decoder_on_background_sub)
            row(R.string.playback_external_forward_subtitles, R.string.playback_external_forward_subtitles_sub)
            row(R.string.playback_external_send_skip_segments, R.string.playback_external_send_skip_segments_sub)
        }
        playback(PlaybackSection.SKIP_SEGMENTS) {
            row(R.string.playback_skip_intro, R.string.playback_skip_intro_sub)
            under(R.string.playback_skip_intro) {
                row(R.string.auto_skip_intro, R.string.auto_skip_intro_sub)
                row(R.string.auto_skip_recap, R.string.auto_skip_recap_sub)
                row(R.string.auto_skip_outro, R.string.auto_skip_outro_sub)
                row(R.string.auto_skip_movie_credits, R.string.auto_skip_movie_credits_sub)
            }
            row(R.string.playback_recognize_openings, R.string.playback_recognize_openings_sub)
            row(R.string.playback_share_openings, R.string.playback_share_openings_sub)
        }
        playback(PlaybackSection.PLAYER_INTERFACE) {
            row(R.string.playback_parental_guide, R.string.playback_parental_guide_sub)
            row(R.string.playback_exo_chapters_title, R.string.playback_exo_chapters_sub)
            row(R.string.playback_chapter_title_title, R.string.playback_chapter_title_sub)
        }
        playback(PlaybackSection.AUDIO) {
            row(R.string.audio_preferred_lang)
            row(R.string.sub_secondary_lang)
            row(R.string.audio_skip_silence, R.string.audio_skip_silence_sub)
            row(R.string.audio_night_mode, R.string.audio_night_mode_sub)
            row(R.string.audio_remember_delay_per_device, R.string.audio_remember_delay_per_device_sub)
            row(R.string.audio_decoder_priority)
            row(R.string.audio_enable_downmix_title, R.string.audio_enable_downmix_subtitle)
            row(R.string.audio_number_of_channels)
            under(R.string.audio_enable_downmix_title) {
                row(R.string.audio_maintain_original_audio_on_downmix_title, R.string.audio_maintain_original_audio_on_downmix_subtitle)
                row(R.string.audio_downmix_lfe_level, R.string.audio_downmix_lfe_level_sub)
            }
            if (!com.nuvio.tv.mobile.MobileMode.phoneDevice) row(R.string.audio_tunneled, R.string.audio_tunneled_sub)
            row(R.string.audio_transcoding_title, R.string.audio_transcoding_sub)
            row(R.string.audio_transcoding_codec_truehd, R.string.audio_transcoding_codec_truehd_sub)
            row(R.string.audio_transcoding_codec_dts, R.string.audio_transcoding_codec_dts_sub)
            row(R.string.audio_transcoding_codec_dts_hd, R.string.audio_transcoding_codec_dts_hd_sub)
            row(R.string.audio_transcoding_codec_eac3, R.string.audio_transcoding_codec_eac3_sub)
            row(R.string.audio_transcoding_codec_other, R.string.audio_transcoding_codec_other_sub)
            row(R.string.audio_transcoding_limit_eac3_51, R.string.audio_transcoding_limit_eac3_51_sub)
        }
        playback(PlaybackSection.SUBTITLES) {
            row(R.string.sub_preferred_lang)
            row(R.string.sub_secondary_lang)
            row(R.string.sub_use_forced_subtitles, R.string.sub_use_forced_subtitles_desc)
            row(R.string.sub_show_only_preferred_languages)
            row(R.string.sub_strip_sdh, R.string.sub_strip_sdh_desc)
            row(R.string.sub_libass, R.string.sub_libass_sub)
            under(R.string.sub_libass) {
                row(R.string.sub_libass_render_mode)
                row(R.string.sub_libass_render_scale, R.string.sub_libass_render_scale_sub)
            }
            row(R.string.autosync_setting_title, R.string.autosync_setting_description)
            under(R.string.autosync_setting_title) { row(R.string.autosync_tolerance_title, R.string.autosync_tolerance_description) }
            // The speech model's row shows its size in its name.
            row(string(R.string.audio_sync_setting_title), string(R.string.audio_sync_setting_description) + " English Speech Model")
            under(R.string.audio_sync_setting_title) { row(R.string.audio_sync_sampling_title, R.string.audio_sync_sampling_description) }
        }
        playback(PlaybackSection.SUBTITLES, R.string.dual_sub_title) {
            row(R.string.dual_sub_auto, R.string.dual_sub_auto_desc)
            row(R.string.dual_sub_size)
            row(R.string.dual_sub_color)
            row(R.string.dual_sub_position)
        }
        playback(PlaybackSection.SEEK_THUMBNAILS) {
            row(R.string.iptv_thumbs_title, R.string.iptv_thumbs_subtitle)
            row(R.string.iptv_thumbs_seekr_key, R.string.iptv_thumbs_seekr_key_desc)
            row(R.string.iptv_thumbs_include_4k, R.string.iptv_thumbs_include_4k_desc)
            row(R.string.iptv_thumbs_when_to_make)
            row(R.string.iptv_thumbs_storage_limit, R.string.iptv_thumbs_storage_limit_desc)
            row(R.string.iptv_thumbs_clear, R.string.iptv_thumbs_clear_desc)
        }
        playback(PlaybackSection.VIDEO) {
            if (!com.nuvio.tv.mobile.MobileMode.phoneDevice) row(R.string.playback_afr_mode)
            if (!com.nuvio.tv.mobile.MobileMode.phoneDevice) row(R.string.playback_resolution_matching)
            row(R.string.player_zoom_remember, R.string.player_zoom_remember_sub)
            row(R.string.dv7_handling_title)
            row(R.string.audio_dv7_preserve_mapping_title, R.string.audio_dv7_preserve_mapping_sub, or = R.string.dv7_handling_title)
            row(R.string.audio_dv5_to_dv81_title, R.string.audio_dv5_to_dv81_sub)
            row(R.string.audio_zero_dovi_l5_title, R.string.audio_zero_dovi_l5_sub)
            row(R.string.audio_strip_hdr10plus_title, R.string.audio_strip_hdr10plus_sub)
            if (!com.nuvio.tv.mobile.MobileMode.phoneDevice) row(R.string.playback_true_black_letterbox, R.string.playback_true_black_letterbox_sub)
            row(R.string.audio_mpv_hwdec_title)
            row(R.string.audio_mpv_hi10p_gnext_sw_title, R.string.audio_mpv_hi10p_gnext_sw_subtitle)
        }
        playback(PlaybackSection.BUFFER_NETWORK) {
            row(R.string.playback_net_nuvio_performance_mode, R.string.playback_net_nuvio_performance_mode_sub)
            row(R.string.playback_buffer_custom, R.string.playback_buffer_custom_sub)
            under(R.string.playback_buffer_custom) {
                row(R.string.playback_buffer_min, R.string.playback_buffer_min_sub)
                row(R.string.playback_buffer_max, R.string.playback_buffer_max_sub)
                row(R.string.playback_buffer_initial, R.string.playback_buffer_initial_sub)
                row(R.string.playback_buffer_after_rebuffer, R.string.playback_buffer_after_rebuffer_sub)
                row(R.string.playback_buffer_back, R.string.playback_buffer_back_sub)
                row(R.string.playback_buffer_managed, R.string.playback_buffer_managed_sub)
                row(R.string.playback_buffer_target, R.string.playback_buffer_target_sub)
                row(R.string.playback_buffer_allow_large, R.string.playback_buffer_allow_large_sub)
            }
            row(R.string.playback_buffer_adaptive, R.string.playback_buffer_adaptive_sub)
            row(R.string.playback_net_custom, R.string.playback_net_custom_sub)
            under(R.string.playback_net_custom) {
                row(R.string.playback_cache_vod, R.string.playback_cache_vod_sub)
                row(R.string.playback_cache_auto_size, R.string.playback_cache_auto_size_sub)
                row(R.string.playback_cache_vod_size, R.string.playback_cache_vod_size_sub)
                row(R.string.playback_net_parallel, R.string.playback_net_parallel_sub)
                row(R.string.playback_net_connection_count, R.string.playback_net_connection_count_sub)
                row(R.string.playback_net_chunk_size, R.string.playback_net_chunk_size_sub)
            }
        }
        playback(PlaybackSection.P2P) {
            row(R.string.p2p_consent_enable)
            row(R.string.settings_p2p_hide_stats_title, R.string.settings_p2p_hide_stats_subtitle)
            row(R.string.settings_p2p_profile_title)
            row(R.string.settings_p2p_cache_size_title, R.string.settings_p2p_cache_size_description)
            row(R.string.settings_p2p_clear_cache_title)
        }
        playback(PlaybackSection.STREAM_SELECTION) {
            row(R.string.best_match_title, R.string.best_match_sub)
            row(R.string.load_before_play_title, R.string.load_before_play_sub)
            row(R.string.switch_sources_that_stop_title, R.string.switch_sources_that_stop_sub)
            row(R.string.app_sources_title, R.string.app_sources_sub)
            row(R.string.autoplay_stream_selection)
            under(R.string.autoplay_stream_selection) {
                row(R.string.autoplay_regex_title)
                row(R.string.autoplay_fallback_next_source)
                row(R.string.autoplay_fallback_max_sources, R.string.autoplay_fallback_max_sources_sub)
                row(R.string.autoplay_fallback_startup_timeout, R.string.autoplay_fallback_startup_timeout_sub)
                row(R.string.autoplay_scope)
                row(R.string.autoplay_allowed_addons)
                row(R.string.autoplay_allowed_plugins)
            }
            row(R.string.autoplay_timeout_title, R.string.autoplay_timeout_sub)
            row(R.string.autoplay_preload_next_episode, R.string.autoplay_preload_next_episode_sub)
            row(R.string.autoplay_reuse_last_link, R.string.autoplay_reuse_last_link_sub)
            under(R.string.autoplay_reuse_last_link) { row(R.string.autoplay_last_link_cache) }
            row(R.string.quality_rules_title, R.string.quality_rules_subtitle)
            row(R.string.stream_sort_sources, R.string.stream_sort_sources_sub)
            under(R.string.quality_rules_title) {
                row(R.string.quality_low_groups_title, R.string.quality_low_groups_subtitle)
                row(R.string.quality_trusted_groups_title, R.string.quality_trusted_groups_subtitle)
                row(R.string.debrid_stream_size_range_title, R.string.debrid_stream_size_range_subtitle)
                row(R.string.quality_rules_reset_title, R.string.quality_rules_reset_subtitle)
            }
        }
        playback(PlaybackSection.UP_NEXT) {
            row(R.string.autoplay_next_episode, R.string.autoplay_next_episode_sub)
            row(R.string.autoplay_next_episode_fallback, R.string.autoplay_next_episode_fallback_sub)
            row(R.string.autoplay_threshold_mode)
            row(R.string.autoplay_threshold_pct_title, R.string.autoplay_threshold_pct_sub, or = R.string.autoplay_threshold_mode)
            row(R.string.autoplay_threshold_min_title, R.string.autoplay_threshold_pct_sub, or = R.string.autoplay_threshold_mode)
            row(R.string.still_watching_setting_title, R.string.still_watching_setting_sub)
            under(R.string.still_watching_setting_title) { row(R.string.still_watching_threshold_title, R.string.still_watching_threshold_sub) }
            row(R.string.autoplay_prefer_binge_group, R.string.autoplay_prefer_binge_group_sub)
            row(R.string.autoplay_reuse_binge_group, R.string.autoplay_reuse_binge_group_sub)
            row(R.string.autoplay_post_play_recommendations, R.string.autoplay_post_play_recommendations_sub)
            under(R.string.autoplay_post_play_recommendations) { row(R.string.autoplay_post_play_movie_threshold, R.string.autoplay_post_play_movie_threshold_sub) }
            row(R.string.playback_order_title, R.string.playback_order_setting_sub)
        }
        playback(PlaybackSection.TV_SETUP) {
            row(R.string.tv_setup_apply_title)
            row(R.string.tv_setup_undo_title, R.string.tv_setup_undo_subtitle, or = R.string.tv_setup_recheck_title)
            row(R.string.tv_setup_recheck_title, R.string.tv_setup_recheck_subtitle)
        }
    }
    group(SettingsCategory.LAYOUT) { row(R.string.usenet_section_search, R.string.search_results_page_desc) }
    group(SettingsCategory.LAYOUT, SEARCH_RESULTS_PAGE, string(R.string.usenet_section_search)) {
        row(R.string.iptv_settings_search_results_order)
        row(R.string.muisearch_opens_guide)
        row(R.string.muisearch_opens_on_demand)
        row(R.string.muisearch_results_look)
        row(R.string.iptv_settings_preview_channels_behind_search, R.string.iptv_settings_ok_on_a_channel_plays_it_behind_the)
    }
    if (!essentialMode) layout(LayoutSection.HOME_CONTENT) {
            row(R.string.settings_home_screen_rows, R.string.settings_home_screen_rows_subtitle)
            under(R.string.settings_home_screen_rows) {
                row(R.string.catalog_order_title)
                row(R.string.home_rows_add_button, R.string.home_rows_add_button_hint)
                row(R.string.settings_home_live_row)
                row(R.string.settings_home_live_row_show, R.string.iptv_settings_for_this_profile_tucked_above_your_top_row)
                liveRow()
                row(R.string.settings_home_row_names, R.string.settings_home_row_names_desc)
                row(R.string.home_rows_playlist_names, R.string.home_rows_playlist_names_hint)
                row(R.string.catalog_order_follow_addons, R.string.catalog_order_follow_addons_desc)
                row(R.string.home_rows_option_name)
                row(R.string.home_rows_option_channels)
                row(R.string.home_rows_option_vod)
                row(R.string.home_rows_option_sports)
                row(R.string.home_rows_option_soon, R.string.home_rows_option_soon_hint)
                row(R.string.home_rows_option_limit)
                row(R.string.home_rows_option_sort)
                row(R.string.home_rows_option_shape)
                row(R.string.home_rows_option_ok)
                row(R.string.home_rows_option_next)
                row(R.string.home_rows_option_hide_empty, R.string.home_rows_option_hide_empty_hint)
                row(R.string.home_rows_option_remove)
            }
            row(R.string.layout_hero_catalogs, R.string.layout_hero_catalogs_sub, or = R.string.settings_home_screen_rows) // Modern has no choice of its own
            if (!com.nuvio.tv.mobile.MobileMode.scaffoldShown) row(R.string.layout_collection_item_preview, R.string.layout_collection_item_preview_sub)
            row(R.string.collections_card_title, R.string.collections_card_subtitle)
            row(R.string.layout_hide_unreleased, R.string.layout_hide_unreleased_sub)
            row(R.string.layout_hero_description_auto_scroll, R.string.layout_hero_description_auto_scroll_sub)
    }
    if (!essentialMode) layout(LayoutSection.CONTINUE_WATCHING) {
            row(R.string.layout_cw_enabled, R.string.layout_cw_enabled_sub)
            row(R.string.layout_use_episode_thumbnails_cw, R.string.layout_use_episode_thumbnails_cw_sub, or = R.string.layout_use_episode_thumbnails_calendar)
            row(R.string.layout_blur_cw_next_up, R.string.layout_blur_cw_next_up_sub, or = R.string.layout_blur_calendar)
            row(R.string.layout_show_premieres_in_cw, R.string.layout_show_premieres_in_cw_sub)
            row(R.string.layout_next_up_furthest_episode, R.string.layout_next_up_furthest_episode_sub)
            row(R.string.layout_show_unaired_next_up, R.string.layout_show_unaired_next_up_sub)
            row(R.string.layout_cw_click_action, R.string.layout_cw_click_action_sub)
            row(R.string.layout_cw_sort_mode, R.string.layout_cw_sort_mode_sub)
    }
    if (!essentialMode) layout(LayoutSection.FOCUSED_POSTER) {
            row(R.string.layout_autoplay_trailer, R.string.layout_autoplay_trailer_sub, or = R.string.layout_autoplay_trailer_expanded)
            under(R.string.layout_autoplay_trailer) {
                row(R.string.layout_trailer_muted)
                row(R.string.layout_trailer_continue_in_details, R.string.layout_trailer_continue_in_details_sub)
                row(R.string.layout_trailer_location, R.string.layout_trailer_location_sub)
            }
    }
    if (!essentialMode) layout(LayoutSection.DETAIL_PAGE) {
            row(R.string.audio_autoplay_trailers, R.string.audio_autoplay_trailers_sub)
            under(R.string.audio_autoplay_trailers) { row(R.string.audio_trailer_delay) }
            row(R.string.layout_trailer_play_in_background, R.string.layout_trailer_play_in_background_sub)
            row(R.string.layout_trailer_pause_on_scroll, R.string.layout_trailer_pause_on_scroll_sub)
            row(R.string.layout_trailer_4k, R.string.layout_trailer_4k_sub)
            row(R.string.layout_trailer_subtitles, R.string.layout_trailer_subtitles_sub)
            row(R.string.layout_trailer_button, R.string.layout_trailer_button_sub)
            row(R.string.layout_prefer_external_meta, R.string.layout_prefer_external_meta_sub)
            row(R.string.layout_show_full_release_date, R.string.layout_show_full_release_date_sub)
    }
    pages.advanced(essentialMode)
    pages.about()
}.distinctBy { listOf(it.title, it.breadcrumb, it.destination) }
