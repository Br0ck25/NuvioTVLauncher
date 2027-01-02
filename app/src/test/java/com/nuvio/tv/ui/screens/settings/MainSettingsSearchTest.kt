package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MainSettingsSearchTest {
    @Test
    fun `a title match outranks subtitle and breadcrumb matches`() {
        val actual = SettingsSearchResult(SettingsCategory.LIVE_TV, "Hidden Groups", "Live TV › Setup")
        val related = SettingsSearchResult(SettingsCategory.SPORTS, "Preferred Channels", "Sports", "Filter by hidden groups")
        assertEquals(listOf(actual, related), findSettings(listOf(related, actual), "  Hidden  Groups "))
        assertTrue(findSettings(listOf(related, actual), "  ").isEmpty())
    }

    @Test
    fun `a look setting's result opens its piece of Themes and Look`() {
        val catalogue = settingsSearchCatalogue(mapOf(SettingsCategory.APPEARANCE to "Themes & Look"), false) { id ->
            when (id) {
                R.string.iptv_settings_24_hour_clock -> "24-hour clock"
                R.string.look_live -> "Live TV & Sports"
                else -> "resource $id"
            }
        }
        val result = findSettings(catalogue, "24-hour clock").single()
        assertEquals("Themes & Look › Live TV & Sports", result.breadcrumb)
        assertEquals(SettingsSearchDestination(SettingsCategory.APPEARANCE, LookPiece.LIVE_TV.name), result.destination)
        assertTrue(catalogue.all { it.category == SettingsCategory.APPEARANCE })
    }

    @Test
    fun `backing up by scanning a code with your phone is not offered on the phone`() {
        fun titles(phone: Boolean) = settingsSearchCatalogue(mapOf(SettingsCategory.SHARING to "Account"), false, phone) { "resource $it" }.map { it.title }
        assertTrue("resource ${R.string.iptv_backup_with_phone}" in titles(phone = false))
        assertTrue("resource ${R.string.iptv_backup_with_phone}" !in titles(phone = true))
        assertTrue("resource ${R.string.iptv_backup_save_on_tv}" in titles(phone = true))
    }

    @Test
    fun `with Discover off its search lines are the ratings only`() {
        fun titles(on: Boolean) = settingsSearchCatalogue(mapOf(SettingsCategory.DISCOVER to "Discover"), false, discoverOn = on) { "resource $it" }.map { it.title }
        assertTrue("resource ${R.string.discover_row_picked}" in titles(on = true))
        assertTrue("resource ${R.string.discover_row_picked}" !in titles(on = false))
        assertTrue("resource ${R.string.discover_ratings_enabled}" in titles(on = false))
    }

    @Test
    fun `with only Discover's page off its rows on Home are still found`() {
        val titles = settingsSearchCatalogue(mapOf(SettingsCategory.DISCOVER to "Discover"), false, discoverOn = false, discoverRows = true) { "resource $it" }.map { it.title }
        assertTrue("resource ${R.string.discover_row_picked}" in titles)
        assertTrue("resource ${R.string.discover_your_taste}" !in titles)
    }

    @Test
    fun `sidebar settings are found by the names they had before`() {
        val catalogue = settingsSearchCatalogue(mapOf(SettingsCategory.SIDE_MENU to "Sidebar", SettingsCategory.APPEARANCE to "Themes & Look"), false) { "resource $it" }
        fun found(query: String) = findSettings(catalogue, query).map { it.title }
        assertEquals(listOf("resource ${R.string.iptv_side_menu_put_back_the_usual_order}"), found("Put Back the Usual Order"))
        assertEquals(listOf("resource ${R.string.iptv_settings_open_the_app_on}"), found("When the App Starts"))
        assertTrue("resource ${R.string.look_divider_lines}" in found("Line Above nuTube"))
        assertTrue("resource ${R.string.look_hide_pill}" in found("Hide Floating Pill"))
        assertTrue("resource ${R.string.look_black_background}" in found("AMOLED Mode"))
    }

    @Test
    fun `show download buttons toggle is searchable under Playback Downloads`() {
        val catalogue = settingsSearchCatalogue(mapOf(SettingsCategory.PLAYBACK to "Playback"), false) { id ->
            when (id) {
                R.string.dls_title -> "Downloads"
                R.string.dls_show_download_buttons -> "Show Download Buttons"
                R.string.dls_show_download_buttons_hint -> "Show download options on movie and series pages and in Home menus."
                else -> "resource $id"
            }
        }
        val result = findSettings(catalogue, "Show Download Buttons").single()
        assertEquals("Playback › Downloads", result.breadcrumb)
        assertEquals(
            SettingsSearchDestination(SettingsCategory.PLAYBACK, PlaybackSection.DOWNLOADS.name),
            result.destination
        )
    }

    private val everyPage = SettingsCategory.entries.filter { it != SettingsCategory.SEARCH }.associateWith { it.name }

    @Test
    fun `every settings page has settings in the search list`() {
        for (essential in listOf(true, false)) {
            val found = settingsSearchCatalogue(everyPage, essential) { "resource $it" }.filter { it.destination != null }.map { it.category }.toSet()
            val without = everyPage.keys - found - if (essential) setOf(SettingsCategory.LAYOUT) else emptySet() // Not in Essential
            assertEquals(emptySet<SettingsCategory>(), without)
        }
    }

    @Test
    fun `a setting in a pop-up says which row opens it, and lands there`() {
        val result = settingsSearchCatalogue(mapOf(SettingsCategory.LAYOUT to "Home Content"), false) { "resource $it" }
            .first { it.title == "resource ${R.string.settings_home_row_names}" }
        val rows = "resource ${R.string.settings_home_screen_rows}"
        assertEquals(rows, result.fallback)
        assertTrue(result.breadcrumb.endsWith(" › $rows"))
    }

    @Test
    fun `Auto Refresh Addons is found, and lands on the row that opens the page it is on`() {
        val result = settingsSearchCatalogue(mapOf(SettingsCategory.CONTENT_DISCOVERY to "Content"), false) { "resource $it" }
            .first { it.title == "resource ${R.string.addon_auto_refresh}" }
        assertEquals("resource ${R.string.addon_title}", result.fallback)
    }

    @Test
    fun `a service's own settings open its page and card`() {
        val catalogue = settingsSearchCatalogue(mapOf(SettingsCategory.INTEGRATION to "Integrations", SettingsCategory.DEFAULT_LAUNCHER to "Launcher"), false) { "resource $it" }
        fun to(title: Int) = catalogue.first { it.title == "resource $title" }.destination
        assertEquals(SettingsSearchDestination(SettingsCategory.INTEGRATION, IntegrationSettingsSection.Tmdb.name), to(R.string.tmdb_artwork_title))
        assertEquals(
            SettingsSearchDestination(SettingsCategory.INTEGRATION, IntegrationSettingsSection.Usenet.name, card = UsenetSettingsSection.PLAYBACK.name),
            to(R.string.usenet_fast_mkv)
        )
        assertEquals(SettingsSearchDestination(SettingsCategory.DEFAULT_LAUNCHER, card = "apps"), to(R.string.hidden_apps_title))
    }

    @Test
    fun `Leagues From is found by its name and by the one it had`() {
        val catalogue = settingsSearchCatalogue(mapOf(SettingsCategory.SPORTS to "Sports"), false) { if (it == R.string.iptv_sports_your_region) "Leagues From" else "resource $it" }
        assertEquals("Leagues From", findSettings(catalogue, "Your Region").single().title)
        assertEquals("Leagues From", findSettings(catalogue, "Leagues From").first().title)
    }
}
