package com.nuvio.tv.data.local

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.domain.model.AppFont
import com.nuvio.tv.domain.model.AppSkin
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.BlackBackground
import com.nuvio.tv.domain.model.CustomThemeColors
import com.nuvio.tv.domain.model.SettingsUiStyle
import com.nuvio.tv.domain.model.ThemeChoice
import com.nuvio.tv.domain.model.ThemeSelection
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.theme.MyTheme
import com.nuvio.tv.ui.theme.MyThemes
import com.nuvio.tv.ui.theme.UserTheme
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** The names one kind of device's look is saved under. */
private class LookKeys(
    val theme: Preferences.Key<String>,
    val customColors: Preferences.Key<String>,
    val amoled: Preferences.Key<Boolean>,
    val amoledSurfaces: Preferences.Key<Boolean>,
    val launcherSkin: Preferences.Key<String>,
    val settingsSkin: Preferences.Key<String>,
    /** Whether Settings has the launcher's theme. Unset: it did if both were the same. */
    val settingsFollows: Preferences.Key<Boolean>
)

/** What phones and tablets wear when they have a look of their own ([ThemeDataStore.phoneLook]). */
data class PhoneLook(
    /** They have the TV's: the rest is then the TV's. */
    val sameAsTv: Boolean,
    val skin: ThemeChoice,
    val selection: ThemeSelection,
    val black: BlackBackground
)

/**
 * The look of a profile: theme, accent color, black background and Settings' theme. Phones and tablets have the TV's until
 * they get one of their own ([setPhoneSameAsTv]), which is saved next to it, so every device knows both.
 */
@Singleton
class ThemeDataStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val factory: ProfileDataStoreFactory,
    private val profileManager: ProfileManager
) {
    companion object {
        private const val FEATURE = "theme_settings"
    }

    private fun store(profileId: Int = profileManager.activeProfileId.value) =
        factory.get(profileId, FEATURE)

    private val tv = LookKeys(
        stringPreferencesKey("selected_theme"), stringPreferencesKey("custom_theme_colors"),
        booleanPreferencesKey("amoled_mode"), booleanPreferencesKey("amoled_surfaces_mode"),
        stringPreferencesKey("launcher_skin"), stringPreferencesKey("settings_skin"), booleanPreferencesKey("settings_theme_follows")
    )
    private val phone = LookKeys(
        stringPreferencesKey("phone_selected_theme"), stringPreferencesKey("phone_custom_theme_colors"),
        booleanPreferencesKey("phone_amoled_mode"), booleanPreferencesKey("phone_amoled_surfaces_mode"),
        stringPreferencesKey("phone_launcher_skin"), stringPreferencesKey("phone_settings_skin"), booleanPreferencesKey("phone_settings_theme_follows")
    )
    /** Whether phones and tablets have a look of their own. Unset: the TV's. */
    private val phoneOwnKey = booleanPreferencesKey("phone_theme_own")
    private val fontKey = stringPreferencesKey("selected_font")
    private val settingsUiStyleKey = stringPreferencesKey("settings_ui_style")
    private val myThemesKey = stringPreferencesKey("my_themes")

    /** The look this device wears, and changes. */
    private fun Preferences.mine(): LookKeys = if (this[phoneOwnKey] == true && MobileMode.isPhoneDevice(context)) phone else tv

    private fun Preferences.settingsFollows(keys: LookKeys): Boolean =
        this[keys.settingsFollows] ?: ((this[keys.settingsSkin] ?: AppSkin.CLASSIC.key) == (this[keys.launcherSkin] ?: AppSkin.CLASSIC.key))

    private fun Preferences.selection(keys: LookKeys) = ThemeSelection(
        theme = this[keys.theme]?.let { name -> AppTheme.entries.firstOrNull { it.name == name } },
        customColors = CustomThemeColors.decode(this[keys.customColors])
    )

    private fun Preferences.black(keys: LookKeys) = BlackBackground.of(this[keys.amoled] ?: false, this[keys.amoledSurfaces] ?: false)

    /** The look of phones and tablets, as every device can see and change it. */
    val phoneLook: Flow<PhoneLook> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { prefs ->
            val keys = if (prefs[phoneOwnKey] == true) phone else tv
            PhoneLook(prefs[phoneOwnKey] != true, MyThemes.choice(prefs[keys.launcherSkin], MyThemes.decode(prefs[myThemesKey])), prefs.selection(keys), prefs.black(keys))
        }.distinctUntilChanged()
    }

    /** Phones and tablets get the TV's look, or one of their own: what they had before, or at first the TV's. */
    suspend fun setPhoneSameAsTv(same: Boolean) {
        store().edit { prefs ->
            if (!same && prefs[phone.launcherSkin] == null) {
                fun <T> copy(key: (LookKeys) -> Preferences.Key<T>) { prefs[key(tv)]?.let { prefs[key(phone)] = it } }
                copy { it.theme }; copy { it.customColors }; copy { it.amoled }; copy { it.amoledSurfaces }; copy { it.settingsSkin }; copy { it.settingsFollows }
                prefs[phone.launcherSkin] = prefs[tv.launcherSkin] ?: AppSkin.CLASSIC.key
            }
            prefs[phoneOwnKey] = !same
        }
    }

    val themeSelection: Flow<ThemeSelection> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { prefs ->
            prefs.selection(prefs.mine())
        }
    }

    val selectedFont: Flow<AppFont> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { prefs ->
            val fontName = prefs[fontKey] ?: AppFont.INTER.name
            try {
                AppFont.valueOf(fontName)
            } catch (e: IllegalArgumentException) {
                AppFont.INTER
            }
        }
    }

    val amoledMode: Flow<Boolean> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { prefs ->
            prefs[prefs.mine().amoled] ?: false
        }
    }

    val amoledSurfacesMode: Flow<Boolean> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { prefs ->
            prefs[prefs.mine().amoledSurfaces] ?: false
        }
    }

    val settingsUiStyle: Flow<SettingsUiStyle> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { prefs ->
            val styleName = prefs[settingsUiStyleKey] ?: SettingsUiStyle.CLASSIC.name
            try {
                SettingsUiStyle.valueOf(styleName)
            } catch (e: IllegalArgumentException) {
                SettingsUiStyle.CLASSIC
            }
        }
    }

    /** The themes this profile added. */
    val myThemes: Flow<List<MyTheme>> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { it[myThemesKey] }.distinctUntilChanged().map(MyThemes::decode)
    }

    /** The themes (Classic, Glass, an added one) of the launcher and of Settings. */
    val skins: Flow<Pair<ThemeChoice, ThemeChoice>> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { prefs ->
            val keys = prefs.mine()
            Triple(prefs[keys.launcherSkin], prefs[if (prefs.settingsFollows(keys)) keys.launcherSkin else keys.settingsSkin], prefs[myThemesKey])
        }.distinctUntilChanged().map { (launcher, settings, saved) ->
            // Most profiles use a built-in theme: the added ones are read only for one of them.
            val mine = if (listOf(launcher, settings).any { it?.startsWith(MyTheme.PREFIX) == true }) MyThemes.decode(saved) else emptyList()
            MyThemes.choice(launcher, mine) to MyThemes.choice(settings, mine)
        }
    }

    /** Whether Settings is drawn in the launcher's theme ("Same as Theme"). */
    val settingsFollows: Flow<Boolean> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { it.settingsFollows(it.mine()) }.distinctUntilChanged()
    }

    /** Changes this device's look, or with [forPhone] the one phones and tablets have of their own. */
    private suspend fun edit(forPhone: Boolean = false, change: (MutablePreferences, LookKeys) -> Unit) {
        store().edit { prefs -> change(prefs, if (forPhone) phone else prefs.mine()) }
    }

    /** The launcher's theme, and that of the pieces that follow it. */
    suspend fun setLauncherSkin(skin: ThemeChoice, forPhone: Boolean = false) = edit(forPhone) { prefs, keys ->
        val follows = prefs.settingsFollows(keys)
        prefs[keys.settingsFollows] = follows
        prefs[keys.launcherSkin] = skin.key
        if (follows) prefs[keys.settingsSkin] = skin.key // A device on an older version reads only this
    }

    /** A theme of its own for Settings; null: the launcher's. */
    suspend fun setSettingsSkin(skin: ThemeChoice?) = edit { prefs, keys ->
        prefs[keys.settingsFollows] = skin == null
        prefs[keys.settingsSkin] = skin?.key ?: prefs[keys.launcherSkin] ?: AppSkin.CLASSIC.key
    }

    /** Adds [theme], or updates the one of its name and maker. Null: there is no room. */
    suspend fun addTheme(theme: UserTheme): MyTheme? {
        var added: MyTheme? = null
        store().edit { prefs ->
            val (all, entry) = MyThemes.add(MyThemes.decode(prefs[myThemesKey]), theme, UUID.randomUUID().toString().take(8)) ?: return@edit
            prefs[myThemesKey] = MyThemes.encode(all, MyThemes.removed(prefs[myThemesKey]))
            added = entry
        }
        return added
    }

    /** The launcher goes back to Classic if it used it, and Settings to the launcher's theme. */
    suspend fun removeTheme(theme: MyTheme) {
        store().edit { prefs ->
            val saved = prefs[myThemesKey]
            prefs[myThemesKey] = MyThemes.encode(MyThemes.decode(saved).filterNot { it.id == theme.id }, MyThemes.removed(saved) + theme.id)
            for (keys in listOf(tv, phone)) {
                if (theme.key != prefs[keys.launcherSkin] && theme.key != prefs[keys.settingsSkin]) continue
                val follows = prefs.settingsFollows(keys) || prefs[keys.settingsSkin] == theme.key
                prefs[keys.settingsFollows] = follows
                if (prefs[keys.launcherSkin] == theme.key) prefs[keys.launcherSkin] = AppSkin.CLASSIC.key
                if (follows) prefs[keys.settingsSkin] = prefs[keys.launcherSkin] ?: AppSkin.CLASSIC.key
            }
        }
    }

    suspend fun setTheme(theme: AppTheme, forPhone: Boolean = false) = edit(forPhone) { prefs, keys -> prefs[keys.theme] = theme.name }

    suspend fun setCustomTheme(colors: CustomThemeColors, forPhone: Boolean = false) = edit(forPhone) { prefs, keys ->
        prefs[keys.customColors] = colors.encode()
        prefs[keys.theme] = AppTheme.CUSTOM.name
    }

    suspend fun setFont(font: AppFont) {
        store().edit { prefs ->
            prefs[fontKey] = font.name
        }
    }

    val blackBackground: Flow<BlackBackground> = profileManager.activeProfileId.flatMapLatest { pid ->
        factory.get(pid, FEATURE).data.map { prefs -> prefs.black(prefs.mine()) }
    }

    suspend fun setBlackBackground(black: BlackBackground, forPhone: Boolean = false) = edit(forPhone) { prefs, keys ->
        prefs[keys.amoled] = black != BlackBackground.OFF
        prefs[keys.amoledSurfaces] = black == BlackBackground.EVERYTHING
    }

    suspend fun setSettingsUiStyle(style: SettingsUiStyle) {
        store().edit { prefs ->
            prefs[settingsUiStyleKey] = style.name
        }
    }

    suspend fun getThemeForProfile(profileId: Int): AppTheme? {
        val prefs = factory.get(profileId, FEATURE).data.first()
        return prefs.selection(prefs.mine()).theme
    }

    fun observeThemeForProfile(profileId: Int): Flow<AppTheme?> =
        factory.get(profileId, FEATURE).data.map { prefs -> prefs.selection(prefs.mine()).theme }
}
