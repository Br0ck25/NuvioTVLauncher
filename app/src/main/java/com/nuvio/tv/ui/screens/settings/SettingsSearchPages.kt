package com.nuvio.tv.ui.screens.settings

import androidx.annotation.StringRes
import com.nuvio.tv.R
import com.nuvio.tv.core.build.AppFeaturePolicy
import com.nuvio.tv.mobile.MobileMode

/** The pages of the settings search's list, [settingsSearchCatalogue], that are a page of their own. */
internal class SettingsSearchPages(
    private val categories: Map<SettingsCategory, String>,
    private val phone: Boolean,
    private val string: (Int) -> String,
    private val add: (SettingsSearchResult) -> Unit,
) {
    fun group(
        category: SettingsCategory,
        section: String? = null,
        label: String? = null,
        livePage: LiveTvPage? = null,
        card: String? = null,
        items: SettingsSearchGroup.() -> Unit,
    ) {
        val categoryTitle = categories[category] ?: return
        val breadcrumb = listOfNotNull(categoryTitle, label).distinct().joinToString(" › ")
        SettingsSearchGroup(SettingsSearchDestination(category, section, livePage, card), breadcrumb, null, string, add).items()
    }

    /** [card]: the folded card of the page the rows are in. */
    private fun integration(section: IntegrationSettingsSection, label: String, card: String? = null, items: SettingsSearchGroup.() -> Unit) =
        group(SettingsCategory.INTEGRATION, section.name, label, card = card, items = items)

    private fun usenet(section: UsenetSettingsSection, items: SettingsSearchGroup.() -> Unit) =
        integration(IntegrationSettingsSection.Usenet, "${string(R.string.usenet_title)} › ${string(section.title)}", section.name, items)

    private fun launcher(card: String, @StringRes label: Int, items: SettingsSearchGroup.() -> Unit) =
        group(SettingsCategory.DEFAULT_LAUNCHER, label = string(label), card = card, items = items)

    fun launcher() {
        group(SettingsCategory.DEFAULT_LAUNCHER) { row(R.string.launcher_settings_home_button) }
        launcher("apps", R.string.launcher_settings_section_apps) {
            row(R.string.launcher_settings_apps_row_shown, R.string.launcher_settings_apps_row_shown_desc)
            row(R.string.hidden_apps_title, R.string.hidden_apps_desc)
        }
        launcher("playing", R.string.launcher_settings_section_now_playing) {
            row(R.string.launcher_settings_now_playing_card, R.string.launcher_settings_now_playing_card_desc)
            row(R.string.launcher_settings_resume_after_video, R.string.launcher_settings_resume_after_video_desc)
            row(R.string.launcher_settings_now_playing_controls, R.string.launcher_settings_now_playing_controls_desc)
            row(R.string.launcher_settings_sports_scores, R.string.launcher_settings_sports_scores_desc)
            row(R.string.launcher_settings_playing_dots, R.string.launcher_settings_playing_dots_desc)
            row(R.string.launcher_settings_playing_in_menu, R.string.launcher_settings_playing_in_menu_desc)
        }
        launcher("clock", R.string.launcher_settings_section_clock) {
            row(R.string.launcher_settings_clock_format, R.string.launcher_settings_clock_format_desc)
            row(R.string.launcher_settings_weather_units, R.string.launcher_settings_weather_units_desc)
            row(R.string.launcher_settings_weather_location)
        }
        // Some of these only some TVs have.
        launcher("troubleshooting", R.string.launcher_settings_troubleshooting) {
            row(R.string.launcher_settings_navigation_sounds, R.string.launcher_settings_navigation_sounds_desc)
            row(R.string.launcher_settings_home_choice, R.string.launcher_settings_home_choice_desc, or = R.string.settings_open_home_settings)
            row(R.string.settings_open_home_settings, R.string.launcher_settings_open_home_settings_desc)
            row(R.string.launcher_settings_override, R.string.launcher_settings_override_desc)
            row(R.string.launcher_settings_volume_buttons, R.string.launcher_settings_volume_buttons_desc, or = R.string.launcher_settings_override)
            row(R.string.launcher_settings_keep_override, R.string.launcher_settings_keep_override_desc, or = R.string.launcher_settings_override)
            row(R.string.launcher_settings_wake_recovery, R.string.launcher_settings_wake_recovery_desc, or = R.string.launcher_settings_override)
            row(R.string.launcher_tool_check_home, R.string.launcher_tool_check_home_desc, or = R.string.launcher_settings_override)
            row(R.string.launcher_tool_restore, R.string.launcher_tool_restore_desc, or = R.string.launcher_settings_override)
        }
        group(SettingsCategory.LAUNCHER_BUTTONS) {
            row(R.string.button_mapper_master_toggle, R.string.button_mapper_master_subtitle)
            row(R.string.button_mapper_home_customization_toggle, R.string.button_mapper_home_customization_subtitle)
            row(R.string.button_mapper_add_button, R.string.button_mapper_add_button_subtitle)
            row(R.string.button_mapper_restore_home_defaults, or = R.string.button_mapper_reset_defaults)
            row(R.string.button_mapper_reset_defaults, R.string.button_mapper_reset_defaults_subtitle)
        }
    }

    fun contentAndAddons(essentialMode: Boolean) = group(SettingsCategory.CONTENT_DISCOVERY) {
        row(R.string.addon_title, R.string.settings_content_discovery_addons_list_subtitle)
        under(R.string.addon_title) { row(R.string.addon_auto_refresh, R.string.addon_auto_refresh_subtitle) }
        row(string(R.string.settings_media_servers), string(R.string.settings_media_servers_subtitle) + " Plex, Jellyfin, Emby, Silo")
        under(R.string.settings_media_servers) {
            row(R.string.servers_enabled, R.string.servers_enabled_description)
            row(R.string.servers_catalog_metadata, R.string.servers_catalog_metadata_description)
            row(R.string.servers_import_watch_state, R.string.servers_import_watch_state_description)
            row(R.string.servers_refresh_libraries)
            row(R.string.servers_sign_in_again)
            row(R.string.servers_remove)
        }
        row(R.string.on_demand_source_title, R.string.on_demand_source_subtitle)
        if (AppFeaturePolicy.pluginsEnabled && !essentialMode) row(R.string.plugin_title, R.string.settings_content_discovery_plugins_subtitle)
    }

    fun integrations() {
        group(SettingsCategory.WATCH_PARTY) { row(R.string.party_join_title, R.string.party_join_description) }
        group(SettingsCategory.INTEGRATION, label = string(R.string.settings_tracking_title)) {
            row(R.string.trakt_name, R.string.tracking_accounts_subtitle)
            row(R.string.simkl_name, R.string.tracking_accounts_subtitle)
            row(R.string.mdblist_name, R.string.tracking_accounts_subtitle)
            row(R.string.wetrakr_name, R.string.wetrakr_tracking_description)
            row(R.string.trakt_library_source_title, R.string.trakt_library_source_subtitle)
            row(R.string.trakt_watch_progress_title, R.string.trakt_watch_progress_subtitle)
            // Each shows once its service is connected.
            row(R.string.trakt_more_like_this_source_title, R.string.trakt_more_like_this_source_subtitle, or = R.string.trakt_name)
            row(R.string.tracking_ratings_title, R.string.tracking_ratings_subtitle, or = R.string.trakt_name)
            under(R.string.trakt_name) {
                row(R.string.trakt_continue_watching_window)
                row(R.string.trakt_comments_title, R.string.trakt_comments_subtitle)
            }
            under(R.string.simkl_name) {
                row(R.string.tracking_simkl_anime_id_title, R.string.tracking_simkl_anime_id_subtitle)
                row(R.string.settings_tracking_completion_title, R.string.settings_tracking_completion_subtitle)
                row(R.string.settings_tracking_rewatch_title, R.string.settings_tracking_rewatch_subtitle)
            }
            under(R.string.mdblist_name) { row(R.string.mdblist_library_lists, R.string.mdblist_library_lists_description) }
        }
        group(SettingsCategory.INTEGRATION) {
            row(string(R.string.debrid_title), string(R.string.settings_debrid_subtitle) + " TorBox, Premiumize, Real-Debrid, AllDebrid")
            row(R.string.usenet_title, R.string.settings_usenet_subtitle)
            row("TMDB", string(R.string.settings_tmdb_subtitle))
            row(R.string.mdblist_title, R.string.settings_mdblist_subtitle)
            row("Anime-Skip", string(R.string.settings_animeskip_subtitle))
            row(R.string.webhook_title, R.string.webhook_summary)
        }
        integration(IntegrationSettingsSection.Debrid, string(R.string.debrid_title)) {
            row(R.string.debrid_cloud_library, R.string.debrid_cloud_library_description)
            row(R.string.debrid_enable_title, R.string.debrid_enable_subtitle)
            row(R.string.debrid_formatter_title, R.string.debrid_formatter_subtitle)
            row(R.string.debrid_format_server_results, R.string.debrid_format_server_results_description)
            row(R.string.debrid_formatter_reset_title, R.string.debrid_formatter_reset_subtitle)
            // These show once a service is connected and resolves links.
            under(R.string.debrid_enable_title) {
                row(R.string.debrid_resolve_with, R.string.debrid_resolve_with_description)
                row(R.string.debrid_prepare_instant_playback, R.string.debrid_prepare_instant_playback_description)
                row(R.string.debrid_prepare_stream_count)
                row(R.string.debrid_stream_max_results_title, R.string.debrid_stream_max_results_subtitle)
                row(R.string.debrid_stream_sort_title, R.string.debrid_stream_sort_subtitle)
                row(R.string.debrid_stream_per_resolution_limit_title, R.string.debrid_stream_per_resolution_limit_subtitle)
                row(R.string.debrid_stream_per_quality_limit_title, R.string.debrid_stream_per_quality_limit_subtitle)
                row(R.string.debrid_stream_size_range_title, R.string.debrid_stream_size_range_subtitle)
                DEBRID_FILTERS.forEach { (title, description) -> row(title, description) }
            }
        }
        usenet()
        integration(IntegrationSettingsSection.Tmdb, "TMDB") {
            row(R.string.tmdb_enable_title, R.string.tmdb_enable_subtitle)
            row(R.string.tmdb_modern_home_title, R.string.tmdb_modern_home_subtitle)
            row(R.string.tmdb_enrich_continue_watching_title, R.string.tmdb_enrich_continue_watching_subtitle)
            row(R.string.tmdb_language_title, R.string.tmdb_language_subtitle)
            row(R.string.tmdb_artwork_title, R.string.tmdb_artwork_subtitle)
            row(R.string.tmdb_basic_info_title, R.string.tmdb_basic_info_subtitle)
            row(R.string.tmdb_details_title, R.string.tmdb_details_subtitle)
            row(R.string.tmdb_credits_title, R.string.tmdb_credits_subtitle)
            row(R.string.tmdb_productions_title, R.string.tmdb_productions_subtitle)
            row(R.string.tmdb_networks_title, R.string.tmdb_networks_subtitle)
            row(R.string.tmdb_episodes_title, R.string.tmdb_episodes_subtitle)
            row(R.string.tmdb_season_posters_title, R.string.tmdb_season_posters_subtitle)
            row(R.string.tmdb_trailers_title, R.string.tmdb_trailers_subtitle)
            row(R.string.tmdb_more_like_this_title, R.string.tmdb_more_like_this_subtitle)
            row(R.string.tmdb_collections_title, R.string.tmdb_collections_subtitle)
        }
        integration(IntegrationSettingsSection.MdbList, string(R.string.mdblist_title)) {
            row(R.string.mdblist_enable_title, R.string.mdblist_enable_subtitle)
            row(R.string.mdblist_api_key_title, R.string.mdblist_ratings_credentials_subtitle)
            row(R.string.mdblist_show_on_hero_title, R.string.mdblist_show_on_hero_subtitle)
            RATING_PROVIDERS.forEach { row(ratingProviderLabel(it), string(R.string.mdblist_rating_order_title)) }
        }
        integration(IntegrationSettingsSection.AnimeSkip, "Anime-Skip") {
            row(R.string.animeskip_enable_title, R.string.animeskip_enable_subtitle)
            row(R.string.animeskip_client_id_title, R.string.animeskip_client_id_subtitle)
        }
        integration(IntegrationSettingsSection.Webhooks, string(R.string.webhook_title)) {
            row(R.string.webhook_url)
            row(R.string.webhook_test)
            row(R.string.webhook_enable)
            row(R.string.webhook_movies)
            row(R.string.webhook_episodes)
            row(R.string.webhook_live)
            row(R.string.webhook_chapters)
            row(R.string.webhook_credits)
            row(R.string.webhook_continuous)
        }
    }

    private fun usenet() {
        integration(IntegrationSettingsSection.Usenet, string(R.string.usenet_title)) {
            row(R.string.usenet_builtin_enabled, R.string.usenet_builtin_description)
            row(R.string.usenet_phone_setup, R.string.usenet_phone_setup_description)
        }
        usenet(UsenetSettingsSection.PROVIDERS) {
            row(R.string.usenet_add_provider, R.string.usenet_provider_priority_hint)
            under(R.string.usenet_add_provider) { row(R.string.usenet_provider_tls) }
        }
        usenet(UsenetSettingsSection.INDEXERS) {
            row(R.string.usenet_add_indexer, R.string.usenet_indexer_hint)
            under(R.string.usenet_add_indexer) {
                row(R.string.usenet_fetch_limit, R.string.usenet_fetch_limit_description)
                row(R.string.usenet_search_mode)
                row(R.string.usenet_reject_conflicting_ids, R.string.usenet_reject_conflicting_ids_hint)
                row(R.string.usenet_strict_title_matching, R.string.usenet_strict_title_matching_hint)
                row(R.string.usenet_indexer_timeout, R.string.usenet_indexer_timeout_description)
            }
            row(R.string.usenet_indexer_fallback, R.string.usenet_indexer_fallback_description)
            row(R.string.usenet_hide_duplicates, R.string.usenet_hide_duplicates_description)
        }
        usenet(UsenetSettingsSection.SEARCH) {
            row(R.string.usenet_custom_addon_name, R.string.usenet_custom_addon_name_hint)
            row(R.string.usenet_addon_name_format)
            row(R.string.usenet_filters, R.string.usenet_filters_hint)
            under(R.string.usenet_filters) {
                row(R.string.usenet_min_resolution)
                row(R.string.usenet_max_size)
                row(R.string.usenet_max_age)
                row(R.string.usenet_exclude_low_quality)
                row(R.string.usenet_exclude_full_disc, R.string.usenet_exclude_full_disc_description)
            }
            row(R.string.usenet_sort_priority, R.string.usenet_sort_priority_hint)
            under(R.string.usenet_sort_priority) {
                row(R.string.usenet_ranking_title)
                row(R.string.usenet_ranking_language, R.string.usenet_ranking_language_hint)
                row(R.string.usenet_sort_results)
            }
            row(R.string.usenet_ranking_phone, R.string.usenet_ranking_phone_desc)
            row(R.string.usenet_result_limit, R.string.usenet_result_limit_description)
            row(R.string.usenet_indexer_results, R.string.usenet_indexer_results_description)
            row(R.string.usenet_progressive_results, R.string.usenet_progressive_results_description)
            row(R.string.usenet_available_first, R.string.usenet_available_first_description)
            row(R.string.usenet_stream_formatter, R.string.usenet_stream_formatter_description)
            row(R.string.usenet_show_release_names, R.string.usenet_show_release_names_description, or = R.string.usenet_stream_formatter)
        }
        usenet(UsenetSettingsSection.PLAYBACK) {
            row(R.string.usenet_self_hosted, R.string.usenet_self_hosted_description)
            row(R.string.usenet_search_user_agent, R.string.usenet_search_user_agent_description)
            row(R.string.usenet_download_user_agent, R.string.usenet_download_user_agent_description)
            row(R.string.usenet_fallback, R.string.usenet_fallback_description)
            row(R.string.usenet_fallback_max_attempts, R.string.usenet_fallback_max_attempts_description)
            row(R.string.usenet_hole_filling, R.string.usenet_hole_filling_description)
            under(R.string.usenet_hole_filling) {
                row(R.string.usenet_max_missing_articles, R.string.usenet_max_missing_articles_description)
                row(R.string.usenet_max_consecutive_missing, R.string.usenet_max_consecutive_missing_description)
            }
            row(R.string.usenet_prefetch_results, R.string.usenet_prefetch_results_description)
            row(R.string.usenet_cache_nzb, R.string.usenet_cache_nzb_description)
            row(R.string.usenet_fast_mkv, R.string.usenet_fast_mkv_description)
            row(R.string.usenet_fast_nzb, R.string.usenet_fast_nzb_description)
            row(R.string.usenet_prewarm, R.string.usenet_prewarm_description)
            row(R.string.usenet_profile, R.string.usenet_profile_description)
            row(R.string.usenet_read_ahead, R.string.usenet_read_ahead_description)
            row(R.string.usenet_connections, R.string.usenet_connections_description)
        }
    }

    fun nuTube() = group(SettingsCategory.YOUTUBE) {
        row(R.string.nutube_settings_sign_in, or = R.string.nutube_settings_signed_in)
        row(R.string.nutube_settings_signed_in, or = R.string.nutube_settings_sign_in)
        row(R.string.nutube_settings_thumbnail_previews, R.string.nutube_settings_play_a_preview_when_you_pause_on_a)
        row(R.string.nutube_settings_automatically_select_subtitles, R.string.nutube_settings_start_nutube_videos_with_your_preferred_subtitles_when)
        row(R.string.nutube_settings_content_region, R.string.nutube_settings_the_country_whose_videos_show_in_news_and)
        row(R.string.nutube_settings_autoplay_next_video, R.string.nutube_settings_when_a_video_ends_play_a_related_video)
        row(R.string.media_keep_video_playing, R.string.media_keep_video_playing_hint)
        row(R.string.pip_size_title)
        row(R.string.nutube_settings_device_compatibility)
        row(R.string.nutube_settings_video_format, R.string.nutube_codec_sub)
        row(R.string.nutube_settings_audio_preference)
        row(R.string.nutube_settings_default_quality, R.string.nutube_quality_sub)
        row(R.string.nutube_settings_volume_offset, R.string.nutube_settings_makes_nutube_quieter_or_louder_than_the_other)
        row(R.string.nutube_still_watching_setting, R.string.nutube_still_watching_setting_sub)
        row(string(R.string.nutube_settings_skip_marked_segments), string(R.string.nutube_settings_jumps_past_them_and_shows_what_was_skipped) + " SponsorBlock")
        under(R.string.nutube_settings_skip_marked_segments) {
            row(R.string.nutube_settings_show_a_notice_when_skipping, R.string.nutube_skip_notice_sub)
            row(R.string.nutube_settings_what_to_skip, R.string.nutube_settings_pick_which_kinds_of_marked_segments_are_skipped)
            row(R.string.nutube_sb_ask_title, R.string.nutube_sb_ask_sub)
            row(R.string.nutube_sb_highlight_title, R.string.nutube_sb_highlight_sub)
        }
        row(R.string.youtube_settings_continue_watching_on_home, R.string.youtube_settings_continue_watching_on_home_desc)
        row(R.string.nutube_hidden_rows_title, R.string.nutube_hidden_rows_sub)
        row(R.string.nutube_settings_open_on_the_last_tab_used, R.string.nutube_settings_off_the_page_always_opens_on_the_first)
        row(R.string.nutube_settings_change_the_order, R.string.nutube_settings_pick_a_tab_then_move_it_up_or)
        row(R.string.nutube_settings_shown_tabs, R.string.nutube_settings_pick_which_tabs_show_along_the_top)
        row(R.string.nutube_settings_hide_shorts, R.string.nutube_settings_short_vertical_videos)
        row(R.string.nutube_settings_hide_watched_videos, R.string.nutube_settings_videos_you_ve_mostly_watched_on_this_device)
        row(R.string.nutube_settings_hide_upcoming_videos, R.string.nutube_settings_premieres_and_streams_that_haven_t_started_which)
        row(R.string.nutube_settings_add_a_word_or_phrase, R.string.nutube_settings_videos_with_these_words_in_the_title_or)
        row(string(R.string.nutube_settings_better_titles), string(R.string.nutube_settings_plain_titles_where_the_community_has_written_one) + " DeArrow")
        row(string(R.string.nutube_settings_better_thumbnails), string(R.string.nutube_settings_thumbnails_picked_from_the_video_itself) + " DeArrow")
    }

    /** Sidebar's rows also answer to what they were called before (never shown: a result shows its breadcrumb). */
    fun sidebar() {
        group(SettingsCategory.SIDE_MENU, label = string(R.string.iptv_side_menu_pages)) {
            row(R.string.nav_home, R.string.iptv_settings_home_subtitle)
            row(R.string.nav_search, R.string.iptv_settings_search_subtitle)
            row(R.string.apps_title, R.string.side_menu_apps_sub)
            row(R.string.nav_library, R.string.iptv_settings_library_subtitle)
            row(R.string.nav_discover, R.string.iptv_settings_discover_subtitle)
            under(R.string.nav_discover) { row(R.string.discover_personalized, R.string.discover_personalized_on) }
            row(R.string.calendar_title, R.string.iptv_settings_calendar_subtitle_automatic)
            row(R.string.iptv_settings_live_tv, R.string.iptv_settings_live_tv_subtitle)
            row(R.string.iptv_settings_sports, R.string.sportsui_settings_scores_and_schedules_and_which_of_your_channels)
            row(R.string.iptv_settings_on_demand, R.string.iptv_settings_on_demand_subtitle)
            row(R.string.iptv_settings_recordings, R.string.iptv_settings_recordings_subtitle)
            row(R.string.iptv_od_downloads, R.string.iptv_settings_downloads_subtitle)
            row(com.nuvio.tv.NUTUBE_LABEL, string(R.string.side_menu_nutube_sub))
            row(R.string.music_nav_label, R.string.side_menu_music_sub)
            row(R.string.radio_nav_label, R.string.side_menu_radio_sub)
            if (!MobileMode.scaffoldShown) row(R.string.iptv_gear_settings, R.string.iptv_side_menu_off_settings_leaves_the_side_menu_the_gear)
            row(string(R.string.iptv_side_menu_put_back_the_usual_order), "Put Back the Usual Order of the Menu")
        }
        val phone = MobileMode.phoneDevice
        group(SettingsCategory.SIDE_MENU, label = string(if (phone) R.string.side_menu_startup_sync else R.string.iptv_side_menu_when_the_app_starts)) {
            row(string(R.string.iptv_settings_open_the_app_on), string(R.string.phone_menu_start_hint) + " When the App Starts, opening page")
            if (phone) row(string(if (MobileMode.scaffoldShown) R.string.phone_sync_menu_bar else R.string.phone_same_menu), string(R.string.phone_same_menu_on) + " Same Menu as the Launcher, Sidebar")
        }
    }

    fun advanced(essentialMode: Boolean) {
        val toAdvanced: SettingsSearchGroup.() -> Unit = { row(R.string.experience_mode_switch_to_advanced, R.string.experience_mode_switch_to_advanced_subtitle) }
        group(SettingsCategory.EXPERIENCE, items = toAdvanced)
        group(SettingsCategory.ADVANCED) {
            row(R.string.appearance_language, R.string.appearance_language_subtitle)
            if (essentialMode) toAdvanced() else advancedRows()
        }
        group(SettingsCategory.DEBUG) { // Test builds only
            row(R.string.debug_account_tab_title, R.string.debug_account_tab_subtitle)
            row(R.string.debug_sync_code_title, R.string.debug_sync_code_subtitle)
            row(R.string.advanced_compose_highlighter, R.string.advanced_compose_highlighter_subtitle)
            row(R.string.debug_buffer_logs_title, R.string.debug_buffer_logs_subtitle)
        }
    }

    private fun SettingsSearchGroup.advancedRows() {
        row(R.string.experience_mode_switch_to_essential, R.string.experience_mode_switch_to_essential_subtitle)
        row(R.string.advanced_hide_unused_settings, R.string.advanced_hide_unused_settings_subtitle)
        row(R.string.performance_mode, R.string.performance_mode_desc)
        if (!phone) { // Both are about moving with a remote
            row(R.string.advanced_fast_horizontal_navigation, R.string.advanced_fast_horizontal_navigation_subtitle)
            row(R.string.advanced_nuvio_focus_scroll, R.string.advanced_nuvio_focus_scroll_subtitle)
        }
        row(R.string.advanced_rgb565, R.string.advanced_rgb565_subtitle)
        row(R.string.advanced_hardware_bitmaps, R.string.advanced_hardware_bitmaps_subtitle)
        row(R.string.appearance_startup_splash, R.string.appearance_startup_splash_subtitle)
        row(R.string.advanced_remember_last_profile, if (phone) R.string.phone_last_profile_sub else R.string.advanced_remember_last_profile_subtitle)
        if (com.nuvio.tv.core.diagnostics.SentryInitializer.available) row(R.string.sharing_f_global_sentry_enabled, R.string.advanced_sentry_reports_subtitle)
        if (com.nuvio.tv.data.repository.playbackReportsAvailable) row(R.string.advanced_playback_issue_reports, R.string.advanced_playback_issue_reports_subtitle)
        row(R.string.advanced_player_stats_hud, R.string.advanced_player_stats_hud_subtitle)
        row(R.string.network_speed_test_run, R.string.network_speed_test_subtitle)
        row(R.string.stream_test_card_title)
        row(R.string.advanced_clear_cw_cache)
        row(R.string.dv7_libdovi_mode_row_title, R.string.dv7_libdovi_mode_caption, or = R.string.advanced_clear_cw_cache)
    }

    fun about() = group(SettingsCategory.ABOUT) {
        if (AppFeaturePolicy.inAppUpdatesEnabled) {
            row(R.string.about_update_channel_title, R.string.about_update_channel_subtitle, or = R.string.about_check_updates)
            row(R.string.about_update_banner_title, R.string.about_update_banner_subtitle)
            row(R.string.about_update_optimize_install_title, R.string.about_update_optimize_install_subtitle, or = R.string.about_check_updates)
            row(R.string.about_update_auto_install_title, R.string.about_update_auto_install_subtitle, or = R.string.about_check_updates)
            row(R.string.about_update_auto_install_notice_title, R.string.about_update_auto_install_notice_subtitle, or = R.string.about_update_auto_install_title)
            row(R.string.about_check_updates, R.string.about_check_updates_subtitle)
        }
        row(R.string.about_privacy_policy, R.string.about_privacy_policy_subtitle)
        row(R.string.send_report_title, R.string.send_report_subtitle)
        if (AppFeaturePolicy.supportNuvioEnabled) row(R.string.support_nuvio_name, R.string.about_supporters_contributors_subtitle)
        row(R.string.about_licenses_attributions, R.string.about_licenses_attributions_subtitle)
    }
}

/** Rows of one settings page, or of one part of it. */
internal class SettingsSearchGroup(
    private val destination: SettingsSearchDestination,
    private val breadcrumb: String,
    private val inside: String?,
    private val string: (Int) -> String,
    private val add: (SettingsSearchResult) -> Unit,
) {
    /** [or]: the row a result lands on while this one isn't on the page. */
    fun row(@StringRes title: Int, @StringRes description: Int? = null, @StringRes or: Int? = null) =
        row(string(title), description?.let(string).orEmpty(), or?.let(string) ?: inside)

    fun row(title: String, description: String = "", or: String? = inside) {
        add(SettingsSearchResult(destination.category, title, breadcrumb, description, destination, or.takeIf { it != title }))
    }

    /** Settings that are in the pop-up [parent] opens, or that show once it is on: without them there, a result lands on [parent]. */
    fun under(@StringRes parent: Int, items: SettingsSearchGroup.() -> Unit) {
        val name = string(parent)
        SettingsSearchGroup(destination, "$breadcrumb › $name", name, string, add).items()
    }

    /** The Live TV row's own settings, on Live TV's page and in Home Screen Rows. */
    fun liveRow() {
        row(R.string.iptv_settings_channels_in_the_row, R.string.iptv_settings_which_channels_appear_favorites_recently_watched_or_one)
        row(R.string.iptv_settings_row_title, R.string.iptv_settings_the_name_shown_above_the_row)
        row(R.string.iptv_settings_row_order, R.string.iptv_settings_your_order_channel_number_or_the_shows_ending)
        row(R.string.iptv_settings_ok_opens_the_guide, R.string.iptv_settings_off_ok_plays_the_channel_full_screen_on)
        row(R.string.iptv_settings_show_what_s_next, R.string.iptv_settings_a_next_9_00_the_news_line_on)
        row(R.string.iptv_settings_compact_cards, R.string.iptv_settings_just_the_logo_and_the_show_name)
    }
}

private val RATING_PROVIDERS = listOf("trakt", "imdb", "tmdb", "tomatoes", "audience", "letterboxd", "metacritic", "mal")

private val DEBRID_FILTERS = listOf(
    R.string.debrid_picker_preferred_resolutions_title to R.string.debrid_picker_preferred_resolutions_subtitle,
    R.string.debrid_picker_required_resolutions_title to R.string.debrid_picker_required_resolutions_subtitle,
    R.string.debrid_picker_excluded_resolutions_title to R.string.debrid_picker_excluded_resolutions_subtitle,
    R.string.debrid_picker_preferred_qualities_title to R.string.debrid_picker_preferred_qualities_subtitle,
    R.string.debrid_picker_required_qualities_title to R.string.debrid_picker_required_qualities_subtitle,
    R.string.debrid_picker_excluded_qualities_title to R.string.debrid_picker_excluded_qualities_subtitle,
    R.string.debrid_picker_preferred_visual_tags_title to R.string.debrid_picker_preferred_visual_tags_subtitle,
    R.string.debrid_picker_required_visual_tags_title to R.string.debrid_picker_required_visual_tags_subtitle,
    R.string.debrid_picker_excluded_visual_tags_title to R.string.debrid_picker_excluded_visual_tags_subtitle,
    R.string.debrid_picker_preferred_audio_tags_title to R.string.debrid_picker_preferred_audio_tags_subtitle,
    R.string.debrid_picker_required_audio_tags_title to R.string.debrid_picker_required_audio_tags_subtitle,
    R.string.debrid_picker_excluded_audio_tags_title to R.string.debrid_picker_excluded_audio_tags_subtitle,
    R.string.debrid_picker_preferred_audio_channels_title to R.string.debrid_picker_preferred_audio_channels_subtitle,
    R.string.debrid_picker_required_audio_channels_title to R.string.debrid_picker_required_audio_channels_subtitle,
    R.string.debrid_picker_excluded_audio_channels_title to R.string.debrid_picker_excluded_audio_channels_subtitle,
    R.string.debrid_picker_preferred_encodes_title to R.string.debrid_picker_preferred_encodes_subtitle,
    R.string.debrid_picker_required_encodes_title to R.string.debrid_picker_required_encodes_subtitle,
    R.string.debrid_picker_excluded_encodes_title to R.string.debrid_picker_excluded_encodes_subtitle,
    R.string.debrid_picker_preferred_languages_title to R.string.debrid_picker_preferred_languages_subtitle,
    R.string.debrid_picker_required_languages_title to R.string.debrid_picker_required_languages_subtitle,
    R.string.debrid_picker_excluded_languages_title to R.string.debrid_picker_excluded_languages_subtitle,
    R.string.debrid_picker_required_release_groups_title to R.string.debrid_picker_required_release_groups_subtitle,
    R.string.debrid_picker_excluded_release_groups_title to R.string.debrid_picker_excluded_release_groups_subtitle,
)
