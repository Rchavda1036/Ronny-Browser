package com.ronnyapps.ronnybrowser.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ronnyapps.ronnybrowser.core.SmartUrlUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ronny_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED Pure Black")
}

enum class AccentPreset(val label: String, val primaryHex: Long, val secondaryHex: Long) {
    CYAN("Ocean Cyan", 0xFF38BDF8L, 0xFF818CF8L),
    INDIGO("Electric Indigo", 0xFF818CF8L, 0xFFC084FCL),
    EMERALD("Emerald Pulse", 0xFF34D399L, 0xFF38BDF8L),
    CORAL("Sunset Coral", 0xFFFB7185L, 0xFFFB923CL),
    VIOLET("Royal Violet", 0xFFA78BFAL, 0xFFF472B6L)
}

data class BrowserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.CYAN,
    val forceDarkWebpages: Boolean = true,
    val bottomBarAutoHide: Boolean = true,
    val adBlockEnabled: Boolean = true,
    val adBlockWhitelistedHosts: Set<String> = emptySet(),
    val homePageUrl: String = SmartUrlUtils.HOME_URL,
    val searchEngineUrl: String = SmartUrlUtils.DEFAULT_SEARCH_ENGINE,
    val seekIntervalSeconds: Int = 10,
    val autoOpenNativePlayer: Boolean = false,
    val backgroundAudioPlayback: Boolean = true,
    val maxConcurrentDownloads: Int = 3,
    val showPublicDownloadsInMenus: Boolean = false,
    val discreetNotifications: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val FORCE_DARK_WEBPAGES = booleanPreferencesKey("force_dark_webpages")
        val BOTTOM_BAR_AUTO_HIDE = booleanPreferencesKey("bottom_bar_auto_hide")
        val ADBLOCK_ENABLED = booleanPreferencesKey("adblock_enabled")
        val ADBLOCK_WHITELIST = stringSetPreferencesKey("adblock_whitelist")
        val HOME_PAGE_URL = stringPreferencesKey("home_page_url")
        val SEEK_INTERVAL = intPreferencesKey("seek_interval_seconds")
        val AUTO_OPEN_NATIVE_PLAYER = booleanPreferencesKey("auto_open_native_player")
        val BACKGROUND_AUDIO = booleanPreferencesKey("background_audio_playback")
        val MAX_CONCURRENT_DOWNLOADS = intPreferencesKey("max_concurrent_downloads")
        val SHOW_PUBLIC_DOWNLOADS = booleanPreferencesKey("show_public_downloads_in_menus")
        val DISCREET_NOTIFICATIONS = booleanPreferencesKey("discreet_notifications")
    }

    val settingsFlow: Flow<BrowserSettings> = context.settingsDataStore.data.map { prefs ->
        BrowserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.CYAN,
            forceDarkWebpages = prefs[Keys.FORCE_DARK_WEBPAGES] ?: true,
            bottomBarAutoHide = prefs[Keys.BOTTOM_BAR_AUTO_HIDE] ?: true,
            adBlockEnabled = prefs[Keys.ADBLOCK_ENABLED] ?: true,
            adBlockWhitelistedHosts = prefs[Keys.ADBLOCK_WHITELIST] ?: emptySet(),
            homePageUrl = prefs[Keys.HOME_PAGE_URL] ?: SmartUrlUtils.HOME_URL,
            searchEngineUrl = SmartUrlUtils.DEFAULT_SEARCH_ENGINE,
            seekIntervalSeconds = prefs[Keys.SEEK_INTERVAL] ?: 10,
            autoOpenNativePlayer = prefs[Keys.AUTO_OPEN_NATIVE_PLAYER] ?: false,
            backgroundAudioPlayback = prefs[Keys.BACKGROUND_AUDIO] ?: true,
            maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT_DOWNLOADS] ?: 3).coerceIn(1, 5),
            showPublicDownloadsInMenus = prefs[Keys.SHOW_PUBLIC_DOWNLOADS] ?: false,
            discreetNotifications = prefs[Keys.DISCREET_NOTIFICATIONS] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentPreset(preset: AccentPreset) = edit { it[Keys.ACCENT_PRESET] = preset.name }
    suspend fun setForceDarkWebpages(enabled: Boolean) = edit { it[Keys.FORCE_DARK_WEBPAGES] = enabled }
    suspend fun setBottomBarAutoHide(enabled: Boolean) = edit { it[Keys.BOTTOM_BAR_AUTO_HIDE] = enabled }
    suspend fun setAdBlockEnabled(enabled: Boolean) = edit { it[Keys.ADBLOCK_ENABLED] = enabled }
    suspend fun setHomePageUrl(url: String) = edit {
        it[Keys.HOME_PAGE_URL] = url.trim().ifBlank { SmartUrlUtils.HOME_URL }
    }
    suspend fun setSeekIntervalSeconds(seconds: Int) = edit { it[Keys.SEEK_INTERVAL] = seconds }
    suspend fun setAutoOpenNativePlayer(enabled: Boolean) = edit { it[Keys.AUTO_OPEN_NATIVE_PLAYER] = enabled }
    suspend fun setBackgroundAudioPlayback(enabled: Boolean) = edit { it[Keys.BACKGROUND_AUDIO] = enabled }
    suspend fun setMaxConcurrentDownloads(count: Int) = edit {
        it[Keys.MAX_CONCURRENT_DOWNLOADS] = count.coerceIn(1, 5)
    }
    suspend fun setShowPublicDownloadsInMenus(show: Boolean) = edit {
        it[Keys.SHOW_PUBLIC_DOWNLOADS] = show
    }
    suspend fun setDiscreetNotifications(discreet: Boolean) = edit {
        it[Keys.DISCREET_NOTIFICATIONS] = discreet
    }

    suspend fun toggleSiteAdBlock(host: String) = edit { prefs ->
        val clean = host.removePrefix("www.").lowercase()
        if (clean.isBlank()) return@edit
        val current = prefs[Keys.ADBLOCK_WHITELIST]?.toMutableSet() ?: mutableSetOf()
        if (clean in current) current.remove(clean) else current.add(clean)
        prefs[Keys.ADBLOCK_WHITELIST] = current
    }

    suspend fun clearAdBlockWhitelist() = edit {
        it[Keys.ADBLOCK_WHITELIST] = emptySet()
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsDataStore.edit { prefs -> block(prefs) }
    }
}
