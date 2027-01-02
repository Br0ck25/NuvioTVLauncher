package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.mobile.rememberIsMobileView
import com.nuvio.tv.livetv.modern.modernOptionLabel
import com.nuvio.tv.livetv.ui.BarPart
import com.nuvio.tv.livetv.ui.GuideBackdrops
import com.nuvio.tv.livetv.ui.GuideInfoPart

@Composable
internal fun guideDarknessLabel(level: String): String = stringResource(
    when (level) {
        "darker" -> R.string.iptv_settings_standard
        "solid" -> R.string.iptv_settings_darkest
        else -> R.string.iptv_settings_lightest
    }
)

/** Themes & Look > Live TV & Sports: the guide's background, its size and what it shows. */
@Composable
internal fun LookLiveTv(s: LiveTvSettings, update: ((LiveTvSettings) -> LiveTvSettings) -> Unit) {
    val context = LocalContext.current
    val upright = rememberIsMobileView() // The guide of an upright phone has none of what is left out here

    /** A part of the info panel above the guide. */
    @Composable
    fun part(title: Int, about: Int, key: String) = SettingsToggleRow(
        stringResource(title), stringResource(about), key !in BarPart.parse(s.guideInfoHidden),
        { update { it.copy(guideInfoHidden = BarPart.toggled(it.guideInfoHidden, key)) } }
    )

    LookSection {
    PageChoice(
        label = stringResource(R.string.iptv_settings_guide_sports_background),
        description = stringResource(R.string.iptv_settings_the_backdrop_behind_the_tv_guide_and_the),
        options = GuideBackdrops.all.map { it.first },
        selected = GuideBackdrops.normalize(s.guideBackdrop),
        optionLabel = { guideBackdropLabel(context, it) },
        onSelect = { picked -> update { it.copy(guideBackdrop = picked) } }
    )
    PageChoice(
        label = stringResource(R.string.iptv_guide_gear_guide_darkness),
        options = DARKNESS,
        selected = s.guideInfoBackground.takeIf { it in DARKNESS } ?: DARKNESS.first(),
        optionLabel = { guideDarknessLabel(it) },
        onSelect = { picked -> update { it.copy(guideInfoBackground = picked) } }
    )
    PageChoice(
        label = stringResource(R.string.iptv_settings_modern_size),
        description = stringResource(R.string.iptv_settings_modern_size_summary),
        options = SIZES,
        selected = s.modernSize,
        optionLabel = { modernOptionLabel(context, it) },
        onSelect = { picked -> update { it.copy(modernSize = picked) } }
    )
    PageChoice(
        label = stringResource(R.string.iptv_settings_modern_full_bar),
        description = stringResource(R.string.iptv_settings_modern_full_bar_summary),
        options = BARS,
        selected = if (s.modernFullBar == "full") "fade" else s.modernFullBar,
        optionLabel = { modernOptionLabel(context, it) },
        onSelect = { picked -> update { it.copy(modernFullBar = picked) } }
    )
    PageChoice(
        label = stringResource(R.string.iptv_settings_play_bar_background),
        description = stringResource(R.string.iptv_settings_how_dark_the_play_bar_is_standard_or),
        options = DARKNESS,
        selected = s.panelBackground.takeIf { it in DARKNESS } ?: DARKNESS.first(),
        optionLabel = { guideDarknessLabel(it) },
        onSelect = { picked -> update { it.copy(panelBackground = picked) } }
    )
    if (!upright) {
        SettingsToggleRow(
            stringResource(R.string.iptv_settings_modern_flags),
            stringResource(R.string.iptv_settings_modern_flags_summary),
            s.modernFlags,
            { update { it.copy(modernFlags = !it.modernFlags) } }
        )
        PageChoice( // The cards of Live TV's row on the TV's own home screen
            label = stringResource(R.string.iptv_settings_card_shape),
            description = stringResource(R.string.iptv_settings_match_your_launcher_s_row_wide_for_google),
            options = CARD_SHAPES.keys.toList(),
            selected = s.launcherCardShape.ifBlank { "WIDE" },
            optionLabel = { stringResource(CARD_SHAPES[it] ?: R.string.iptv_settings_wide) },
            onSelect = { shape ->
                update { it.copy(launcherCardShape = shape) }
                com.nuvio.tv.livetv.home.LiveTvLauncherRows.refresh(context, afterMs = 1_500)
            }
        )
    }
    }
    LookSection(stringResource(R.string.iptv_settings_top_of_the_guide)) {
    if (!upright) {
        SettingsToggleRow(
            stringResource(R.string.iptv_settings_show_info_panel),
            stringResource(R.string.iptv_settings_the_panel_with_the_highlighted_show_s_poster),
            s.showProgramDetails,
            { update { it.copy(showProgramDetails = !it.showProgramDetails) } }
        )
    }
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_show_preview_window),
        stringResource(R.string.iptv_settings_the_small_video_of_the_highlighted_channel_in),
        s.showPreview,
        { update { it.copy(showPreview = !it.showPreview) } }
    )
    if (!upright) {
        SettingsToggleRow(
            stringResource(R.string.iptv_settings_smaller_info_panel_preview),
            stringResource(R.string.iptv_settings_shrinks_the_top_of_the_guide_to_about),
            s.smallHeader,
            { update { it.copy(smallHeader = !it.smallHeader) } }
        )
    }
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_show_posters),
        stringResource(R.string.iptv_settings_posters_for_what_s_on_from_your_addons),
        s.showPosters,
        { update { it.copy(showPosters = !it.showPosters) } }
    )
    if (!upright) {
        SettingsToggleRow(
            stringResource(R.string.iptv_settings_show_playlist_name_in_info_panel),
            stringResource(R.string.iptv_settings_which_playlist_the_highlighted_channel_comes_from),
            s.showPlaylistInInfo,
            { update { it.copy(showPlaylistInInfo = !it.showPlaylistInInfo) } }
        )
    }
    }
    if (!upright) LookSection(stringResource(R.string.iptv_settings_info_panel_parts)) {
        part(R.string.iptv_settings_show_channel_name_logo, R.string.iptv_settings_the_channel_line_at_the_top_of_the, GuideInfoPart.CHANNEL)
        part(R.string.iptv_settings_show_live_catch_up_tags, R.string.iptv_settings_the_small_tags_beside_the_channel_name, GuideInfoPart.TAGS)
        part(R.string.iptv_settings_show_title, R.string.iptv_settings_the_big_show_title, GuideInfoPart.TITLE)
        part(R.string.iptv_settings_show_start_end_time, R.string.iptv_settings_like_8_00_pm_9_00_pm, GuideInfoPart.TIME)
        part(R.string.iptv_settings_show_time_left, R.string.iptv_settings_like_25_min_left, GuideInfoPart.LEFT)
        part(R.string.iptv_settings_show_category, R.string.iptv_settings_like_drama_or_sports, GuideInfoPart.CATEGORY)
        part(R.string.iptv_settings_show_progress_bar, R.string.iptv_settings_how_far_into_the_show_you_are, GuideInfoPart.PROGRESS)
        part(R.string.iptv_settings_show_description, R.string.iptv_settings_the_text_about_the_show, GuideInfoPart.DESCRIPTION)
        part(R.string.mui_disp_artwork, R.string.mui_disp_artwork_note, BarPart.POSTER)
    }
    LookSection(stringResource(R.string.iptv_settings_channel_rows)) {
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_show_channel_names),
        stringResource(if (upright) R.string.mobile_live_names_sub else R.string.iptv_settings_off_just_numbers_and_logos_which_leaves_more),
        s.showChannelNames,
        { update { it.copy(showChannelNames = !it.showChannelNames) } }
    )
    if (!upright) {
        if (s.showChannelNames) {
            SettingsToggleRow(
                stringResource(R.string.iptv_settings_detailed_guide_rows),
                stringResource(R.string.iptv_settings_detailed_guide_rows_desc),
                s.detailedGuideRows,
                { update { it.copy(detailedGuideRows = !it.detailedGuideRows) } }
            )
            if (!s.detailedGuideRows) {
                SettingsToggleRow(
                    stringResource(R.string.iptv_settings_two_line_channel_names),
                    stringResource(R.string.iptv_settings_two_line_channel_names_desc),
                    s.twoLineChannelNames,
                    { update { it.copy(twoLineChannelNames = !it.twoLineChannelNames) } }
                )
            }
        }
        SettingsToggleRow(
            stringResource(R.string.iptv_settings_show_channel_numbers),
            stringResource(R.string.iptv_settings_the_number_in_front_of_each_channel),
            s.showChannelNumbers,
            { update { it.copy(showChannelNumbers = !it.showChannelNumbers) } }
        )
        SettingsToggleRow(
            stringResource(R.string.iptv_settings_show_channel_logos),
            stringResource(R.string.iptv_settings_the_logo_in_front_of_each_channel_name),
            s.showChannelLogos,
            { update { it.copy(showChannelLogos = !it.showChannelLogos) } }
        )
    }
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_outline_the_playing_channel),
        stringResource(R.string.iptv_settings_a_red_outline_around_the_channel_you_re),
        s.markPlayingChannel,
        { update { it.copy(markPlayingChannel = !it.markPlayingChannel) } }
    )
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_show_times_in_the_guide),
        stringResource(R.string.iptv_settings_each_show_s_start_and_end_time_under),
        s.showProgramTimes,
        { update { it.copy(showProgramTimes = !it.showProgramTimes) } }
    )
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_show_episode_numbers),
        stringResource(R.string.iptv_settings_episode_numbers_like_s2_e5_after_show_titles),
        s.showEpisodeNumbers,
        { update { it.copy(showEpisodeNumbers = !it.showEpisodeNumbers) } }
    )
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_show_the_now_line),
        stringResource(R.string.iptv_settings_the_line_that_marks_the_current_time_across),
        s.showNowLine,
        { update { it.copy(showNowLine = !it.showNowLine) } }
    )
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_quality_badges),
        stringResource(R.string.iptv_settings_4k_fhd_hd_or_sd_next_to_channels),
        s.showQualityBadges,
        { update { it.copy(showQualityBadges = !it.showQualityBadges) } }
    )
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_frame_rate_on_the_info_bar),
        stringResource(R.string.iptv_settings_shows_how_smooth_the_channel_is_25_30),
        s.showFrameRate,
        { update { it.copy(showFrameRate = !it.showFrameRate) } }
    )
    SettingsToggleRow(
        stringResource(R.string.iptv_settings_24_hour_clock),
        stringResource(R.string.iptv_settings_times_like_20_30_instead_of_8_30),
        s.use24HourClock,
        { update { it.copy(use24HourClock = !it.use24HourClock) } }
    )
    }
}

private val SIZES = listOf("compact", "default", "large", "xlarge")
private val DARKNESS = listOf("standard", "darker", "solid")
private val BARS = listOf("fade", "panel")
private val CARD_SHAPES = mapOf("WIDE" to R.string.iptv_settings_wide, "TALL" to R.string.iptv_settings_tall, "SQUARE" to R.string.iptv_settings_square)

/** What [LookLiveTv] shows, as it came. */
internal fun LiveTvSettings.withStockLook(): LiveTvSettings {
    val stock = LiveTvSettings()
    return copy(
        guideInfoHidden = stock.guideInfoHidden,
        guideBackdrop = stock.guideBackdrop,
        guideInfoBackground = stock.guideInfoBackground,
        panelBackground = stock.panelBackground,
        modernSize = stock.modernSize,
        modernFullBar = stock.modernFullBar,
        modernFlags = stock.modernFlags,
        launcherCardShape = stock.launcherCardShape,
        showProgramDetails = stock.showProgramDetails,
        showPreview = stock.showPreview,
        smallHeader = stock.smallHeader,
        showPosters = stock.showPosters,
        showPlaylistInInfo = stock.showPlaylistInInfo,
        showChannelNames = stock.showChannelNames,
        detailedGuideRows = stock.detailedGuideRows,
        twoLineChannelNames = stock.twoLineChannelNames,
        showChannelNumbers = stock.showChannelNumbers,
        showChannelLogos = stock.showChannelLogos,
        markPlayingChannel = stock.markPlayingChannel,
        showProgramTimes = stock.showProgramTimes,
        showEpisodeNumbers = stock.showEpisodeNumbers,
        showNowLine = stock.showNowLine,
        showQualityBadges = stock.showQualityBadges,
        showFrameRate = stock.showFrameRate,
        use24HourClock = stock.use24HourClock
    )
}
