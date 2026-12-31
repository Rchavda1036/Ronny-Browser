package com.ronnyapps.ronnybrowser.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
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

enum class AppThemeId(
    val displayName: String,
    val isDark: Boolean,
    val backgroundHex: Long,
    val surfaceHex: Long,
    val surfaceContainerHex: Long,
    val surfaceHighHex: Long,
    val onBackgroundHex: Long,
    val onSurfaceVariantHex: Long,
    val outlineHex: Long
) {
    AMOLED_OBSIDIAN(
        displayName = "AMOLED Obsidian",
        isDark = true,
        backgroundHex = 0xFF050507L,
        surfaceHex = 0xFF0B0C10L,
        surfaceContainerHex = 0xFF12141AL,
        surfaceHighHex = 0xFF1A1D26L,
        onBackgroundHex = 0xFFF5F6FAL,
        onSurfaceVariantHex = 0xFFA1A7B5L,
        outlineHex = 0xFF282C38L
    ),
    MIDNIGHT_SLATE(
        displayName = "Midnight Slate",
        isDark = true,
        backgroundHex = 0xFF0D1117L,
        surfaceHex = 0xFF11161DL,
        surfaceContainerHex = 0xFF161B22L,
        surfaceHighHex = 0xFF21262DL,
        onBackgroundHex = 0xFFE6EDF3L,
        onSurfaceVariantHex = 0xFF9198A1L,
        outlineHex = 0xFF30363DL
    ),
    PURE_LIGHT(
        displayName = "Pure Light",
        isDark = false,
        backgroundHex = 0xFFF8F9FBL,
        surfaceHex = 0xFFFFFFFFL,
        surfaceContainerHex = 0xFFFFFFFFL,
        surfaceHighHex = 0xFFECEFF4L,
        onBackgroundHex = 0xFF111318L,
        onSurfaceVariantHex = 0xFF525866L,
        outlineHex = 0xFFD5DAE3L
    ),
    NORD_FROST(
        displayName = "Nord Frost",
        isDark = true,
        backgroundHex = 0xFF2E3440L,
        surfaceHex = 0xFF333946L,
        surfaceContainerHex = 0xFF3B4252L,
        surfaceHighHex = 0xFF434C5EL,
        onBackgroundHex = 0xFFECEFF4L,
        onSurfaceVariantHex = 0xFFB8C2D4L,
        outlineHex = 0xFF4C566AL
    ),
    DRACULA_VIOLET(
        displayName = "Dracula Violet",
        isDark = true,
        backgroundHex = 0xFF1E1B29L,
        surfaceHex = 0xFF231F30L,
        surfaceContainerHex = 0xFF2A263AL,
        surfaceHighHex = 0xFF35304AL,
        onBackgroundHex = 0xFFF4F2FAL,
        onSurfaceVariantHex = 0xFFB3ACC8L,
        outlineHex = 0xFF453E5EL
    ),
    FOREST_CANOPY(
        displayName = "Forest Canopy",
        isDark = true,
        backgroundHex = 0xFF0B1511L,
        surfaceHex = 0xFF0F1C16L,
        surfaceContainerHex = 0xFF14241DL,
        surfaceHighHex = 0xFF1C3128L,
        onBackgroundHex = 0xFFEAF5EFL,
        onSurfaceVariantHex = 0xFF9AB8A8L,
        outlineHex = 0xFF284538L
    ),
    DEEP_OCEAN(
        displayName = "Deep Ocean",
        isDark = true,
        backgroundHex = 0xFF07141CL,
        surfaceHex = 0xFF0A1B25L,
        surfaceContainerHex = 0xFF0F2330L,
        surfaceHighHex = 0xFF163142L,
        onBackgroundHex = 0xFFE8F4FAL,
        onSurfaceVariantHex = 0xFF94B4C6L,
        outlineHex = 0xFF224256L
    ),
    WARM_SEPIA(
        displayName = "Warm Sepia",
        isDark = false,
        backgroundHex = 0xFFF5EFE6L,
        surfaceHex = 0xFFFAF5ECL,
        surfaceContainerHex = 0xFFFFFBF5L,
        surfaceHighHex = 0xFFEDE4D5L,
        onBackgroundHex = 0xFF2C241BL,
        onSurfaceVariantHex = 0xFF6B5D4DL,
        outlineHex = 0xFFD9CCBAL
    ),
    SUNSET_EMBER(
        displayName = "Sunset Ember",
        isDark = true,
        backgroundHex = 0xFF17100EL,
        surfaceHex = 0xFF1D1411L,
        surfaceContainerHex = 0xFF241916L,
        surfaceHighHex = 0xFF32231FL,
        onBackgroundHex = 0xFFFAF0ECL,
        onSurfaceVariantHex = 0xFFC2A89FL,
        outlineHex = 0xFF47332DL
    ),
    ROSE_QUARTZ(
        displayName = "Rose Quartz",
        isDark = false,
        backgroundHex = 0xFFFAF2F4L,
        surfaceHex = 0xFFFFFAFBL,
        surfaceContainerHex = 0xFFFFFFFFL,
        surfaceHighHex = 0xFFF2E4E8L,
        onBackgroundHex = 0xFF24161BL,
        onSurfaceVariantHex = 0xFF6C515BL,
        outlineHex = 0xFFE2CCD4L
    )
}

enum class AccentPreset(
    val displayName: String,
    val darkPrimaryHex: Long,
    val lightPrimaryHex: Long,
    val secondaryHex: Long
) {
    ICE_SILVER("Ice White / Silver", 0xFFE2E8F0L, 0xFF334155L, 0xFF94A3B8L),
    ELECTRIC_BLUE("Electric Blue", 0xFF3B82F6L, 0xFF2563EBL, 0xFF60A5FAL),
    EMERALD("Emerald", 0xFF10B981L, 0xFF059669L, 0xFF34D399L),
    CYBER_CYAN("Cyber Cyan", 0xFF22D3EEL, 0xFF0891B2L, 0xFF38BDF8L),
    ROYAL_PURPLE("Royal Purple", 0xFFA855F7L, 0xFF7C3AEDL, 0xFFC084FCL),
    CRIMSON_CORAL("Crimson Coral", 0xFFF43F5EL, 0xFFE11D48L, 0xFFFB7185L),
    AMBER_GOLD("Amber Gold", 0xFFF59E0BL, 0xFFD97706L, 0xFFFBBF24L),
    ROSE_PINK("Rose Pink", 0xFFEC4899L, 0xFFDB2777L, 0xFFF472B6L)
}

enum class PasscodeScope(val displayName: String) {
    VAULT_ONLY("Private Vault Only (Default)"),
    WHOLE_APP("Entire Ronny Browser App")
}

enum class VaultGridMode(val label: String, val fixedColumns: Int?, val compactMatrix: Boolean = false) {
    AUTO("Auto", null),
    COL_2("2 Col", 2),
    COL_3("3 Col", 3),
    COL_4("4 Col", 4),
    COL_6("6 Col", 6),
    MATRIX_15X6("15 × 6", 6, compactMatrix = true)
}

data class BrowserSettings(
    val themeId: AppThemeId = AppThemeId.AMOLED_OBSIDIAN,
    val accentPreset: AccentPreset = AccentPreset.ICE_SILVER,
    val forceDarkWebpages: Boolean = true,
    val darkModeExcludedHosts: Set<String> = emptySet(),
    val darkModeForcedHosts: Set<String> = emptySet(),
    val bottomBarAutoHide: Boolean = true,
    val adBlockEnabled: Boolean = true,
    val adBlockWhitelistedHosts: Set<String> = emptySet(),
    val blockPopupsEnabled: Boolean = true,
    val popupAllowedHosts: Set<String> = emptySet(),
    val keepGoogleSafeSearchOff: Boolean = true,
    val homePageUrl: String = SmartUrlUtils.HOME_URL,
    val searchEngineUrl: String = SmartUrlUtils.DEFAULT_SEARCH_ENGINE,
    // Home Page Customization
    val homeLogoOnlyMode: Boolean = false,
    val homeSpeedDialColumns: Int = 4,
    val homeSpeedDialRows: Int = 0, // 0 = Unlimited, 1..4 = capped rows
    val homeShowFrequentlyVisited: Boolean = true,
    val homeShowShortcutLabels: Boolean = true,
    // Video Player
    val seekIntervalSeconds: Int = 10,
    val autoOpenNativePlayer: Boolean = false,
    val backgroundAudioPlayback: Boolean = true,
    // Downloads & Vault Granular Speed Controls
    val parallelDownloadingEnabled: Boolean = true,
    val maxConcurrentDownloads: Int = 3,
    val multiThreadedDownloadingEnabled: Boolean = true,
    val downloadThreadCount: Int = 8,
    val vaultGridMode: VaultGridMode = VaultGridMode.AUTO,
    val showPublicDownloadsInMenus: Boolean = false,
    val discreetNotifications: Boolean = false,
    // Security & 4-Digit Passcode
    val passcodeEnabled: Boolean = false,
    val passcodeSaltBase64: String = "",
    val passcodeHashHex: String = "",
    val passcodeScope: PasscodeScope = PasscodeScope.VAULT_ONLY,
    val biometricUnlockEnabled: Boolean = true,
    // Polish & Privacy
    val tactileHapticsEnabled: Boolean = true,
    val hideRecentsContent: Boolean = true,
    val showVaultThumbnails: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id_v2")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset_v2")
        val FORCE_DARK_WEBPAGES = booleanPreferencesKey("force_dark_webpages")
        val DARK_MODE_EXCLUDED = stringSetPreferencesKey("dark_mode_excluded_hosts")
        val DARK_MODE_FORCED = stringSetPreferencesKey("dark_mode_forced_hosts")
        val BOTTOM_BAR_AUTO_HIDE = booleanPreferencesKey("bottom_bar_auto_hide")
        val ADBLOCK_ENABLED = booleanPreferencesKey("adblock_enabled")
        val ADBLOCK_WHITELIST = stringSetPreferencesKey("adblock_whitelist")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups_enabled")
        val POPUP_ALLOWED_HOSTS = stringSetPreferencesKey("popup_allowed_hosts")
        val KEEP_SAFESEARCH_OFF = booleanPreferencesKey("keep_google_safesearch_off")
        val HOME_PAGE_URL = stringPreferencesKey("home_page_url")
        val HOME_LOGO_ONLY = booleanPreferencesKey("home_logo_only_mode")
        val HOME_SPEED_DIAL_COLS = intPreferencesKey("home_speed_dial_columns")
        val HOME_SPEED_DIAL_ROWS = intPreferencesKey("home_speed_dial_rows")
        val HOME_SHOW_FREQ_VISITED = booleanPreferencesKey("home_show_frequently_visited")
        val HOME_SHOW_LABELS = booleanPreferencesKey("home_show_shortcut_labels")
        val SEEK_INTERVAL = intPreferencesKey("seek_interval_seconds")
        val AUTO_OPEN_NATIVE_PLAYER = booleanPreferencesKey("auto_open_native_player")
        val BACKGROUND_AUDIO = booleanPreferencesKey("background_audio_playback")
        val PARALLEL_DL_ENABLED = booleanPreferencesKey("parallel_downloading_enabled")
        val MAX_CONCURRENT_DOWNLOADS = intPreferencesKey("max_concurrent_downloads")
        val MULTI_THREADED_DL_ENABLED = booleanPreferencesKey("multi_threaded_downloading_enabled")
        val DOWNLOAD_THREAD_COUNT = intPreferencesKey("download_thread_count")
        val VAULT_GRID_MODE = stringPreferencesKey("vault_grid_mode")
        val SHOW_PUBLIC_DOWNLOADS = booleanPreferencesKey("show_public_downloads_in_menus")
        val DISCREET_NOTIFICATIONS = booleanPreferencesKey("discreet_notifications")
        val PASSCODE_ENABLED = booleanPreferencesKey("passcode_enabled")
        val PASSCODE_SALT = stringPreferencesKey("passcode_salt_b64")
        val PASSCODE_HASH = stringPreferencesKey("passcode_hash_hex")
        val PASSCODE_SCOPE = stringPreferencesKey("passcode_scope")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_unlock_enabled")
        val TACTILE_HAPTICS = booleanPreferencesKey("tactile_haptics_enabled")
        val HIDE_RECENTS_CONTENT = booleanPreferencesKey("hide_recents_content")
        val SHOW_VAULT_THUMBNAILS = booleanPreferencesKey("show_vault_thumbnails")
    }

    val settingsFlow: Flow<BrowserSettings> = context.settingsDataStore.data.map { prefs ->
        BrowserSettings(
            themeId = prefs[Keys.THEME_ID]?.let { runCatching { AppThemeId.valueOf(it) }.getOrNull() }
                ?: AppThemeId.AMOLED_OBSIDIAN,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.ICE_SILVER,
            forceDarkWebpages = prefs[Keys.FORCE_DARK_WEBPAGES] ?: true,
            darkModeExcludedHosts = prefs[Keys.DARK_MODE_EXCLUDED] ?: emptySet(),
            darkModeForcedHosts = prefs[Keys.DARK_MODE_FORCED] ?: emptySet(),
            bottomBarAutoHide = prefs[Keys.BOTTOM_BAR_AUTO_HIDE] ?: true,
            adBlockEnabled = prefs[Keys.ADBLOCK_ENABLED] ?: true,
            adBlockWhitelistedHosts = prefs[Keys.ADBLOCK_WHITELIST] ?: emptySet(),
            blockPopupsEnabled = prefs[Keys.BLOCK_POPUPS] ?: true,
            popupAllowedHosts = prefs[Keys.POPUP_ALLOWED_HOSTS] ?: emptySet(),
            keepGoogleSafeSearchOff = prefs[Keys.KEEP_SAFESEARCH_OFF] ?: true,
            homePageUrl = prefs[Keys.HOME_PAGE_URL] ?: SmartUrlUtils.HOME_URL,
            searchEngineUrl = SmartUrlUtils.DEFAULT_SEARCH_ENGINE,
            homeLogoOnlyMode = prefs[Keys.HOME_LOGO_ONLY] ?: false,
            homeSpeedDialColumns = (prefs[Keys.HOME_SPEED_DIAL_COLS] ?: 4).coerceIn(3, 6),
            homeSpeedDialRows = (prefs[Keys.HOME_SPEED_DIAL_ROWS] ?: 0).coerceIn(0, 4),
            homeShowFrequentlyVisited = prefs[Keys.HOME_SHOW_FREQ_VISITED] ?: true,
            homeShowShortcutLabels = prefs[Keys.HOME_SHOW_LABELS] ?: true,
            seekIntervalSeconds = prefs[Keys.SEEK_INTERVAL] ?: 10,
            autoOpenNativePlayer = prefs[Keys.AUTO_OPEN_NATIVE_PLAYER] ?: false,
            backgroundAudioPlayback = prefs[Keys.BACKGROUND_AUDIO] ?: true,
            parallelDownloadingEnabled = prefs[Keys.PARALLEL_DL_ENABLED] ?: true,
            maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT_DOWNLOADS] ?: 3).coerceIn(1, 5),
            multiThreadedDownloadingEnabled = prefs[Keys.MULTI_THREADED_DL_ENABLED] ?: true,
            downloadThreadCount = (prefs[Keys.DOWNLOAD_THREAD_COUNT] ?: 8).coerceIn(4, 8),
            vaultGridMode = prefs[Keys.VAULT_GRID_MODE]?.let { runCatching { VaultGridMode.valueOf(it) }.getOrNull() }
                ?: VaultGridMode.AUTO,
            showPublicDownloadsInMenus = prefs[Keys.SHOW_PUBLIC_DOWNLOADS] ?: false,
            discreetNotifications = prefs[Keys.DISCREET_NOTIFICATIONS] ?: false,
            passcodeEnabled = prefs[Keys.PASSCODE_ENABLED] ?: false,
            passcodeSaltBase64 = prefs[Keys.PASSCODE_SALT].orEmpty(),
            passcodeHashHex = prefs[Keys.PASSCODE_HASH].orEmpty(),
            passcodeScope = prefs[Keys.PASSCODE_SCOPE]?.let { runCatching { PasscodeScope.valueOf(it) }.getOrNull() }
                ?: PasscodeScope.VAULT_ONLY,
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            tactileHapticsEnabled = prefs[Keys.TACTILE_HAPTICS] ?: true,
            hideRecentsContent = prefs[Keys.HIDE_RECENTS_CONTENT] ?: true,
            showVaultThumbnails = prefs[Keys.SHOW_VAULT_THUMBNAILS] ?: false
        )
    }

    suspend fun setThemeId(id: AppThemeId) = edit { it[Keys.THEME_ID] = id.name }
    suspend fun setAccentPreset(preset: AccentPreset) = edit { it[Keys.ACCENT_PRESET] = preset.name }
    suspend fun setForceDarkWebpages(enabled: Boolean) = edit { it[Keys.FORCE_DARK_WEBPAGES] = enabled }
    suspend fun setBottomBarAutoHide(enabled: Boolean) = edit { it[Keys.BOTTOM_BAR_AUTO_HIDE] = enabled }
    suspend fun setAdBlockEnabled(enabled: Boolean) = edit { it[Keys.ADBLOCK_ENABLED] = enabled }
    suspend fun setKeepGoogleSafeSearchOff(enabled: Boolean) = edit { it[Keys.KEEP_SAFESEARCH_OFF] = enabled }
    suspend fun setHomePageUrl(url: String) = edit {
        it[Keys.HOME_PAGE_URL] = url.trim().ifBlank { SmartUrlUtils.HOME_URL }
    }
    suspend fun setHomeLogoOnlyMode(enabled: Boolean) = edit { it[Keys.HOME_LOGO_ONLY] = enabled }
    suspend fun setHomeSpeedDialColumns(cols: Int) = edit { it[Keys.HOME_SPEED_DIAL_COLS] = cols.coerceIn(3, 6) }
    suspend fun setHomeSpeedDialRows(rows: Int) = edit { it[Keys.HOME_SPEED_DIAL_ROWS] = rows.coerceIn(0, 4) }
    suspend fun setHomeShowFrequentlyVisited(show: Boolean) = edit { it[Keys.HOME_SHOW_FREQ_VISITED] = show }
    suspend fun setHomeShowShortcutLabels(show: Boolean) = edit { it[Keys.HOME_SHOW_LABELS] = show }
    suspend fun setSeekIntervalSeconds(seconds: Int) = edit { it[Keys.SEEK_INTERVAL] = seconds }
    suspend fun setAutoOpenNativePlayer(enabled: Boolean) = edit { it[Keys.AUTO_OPEN_NATIVE_PLAYER] = enabled }
    suspend fun setBackgroundAudioPlayback(enabled: Boolean) = edit { it[Keys.BACKGROUND_AUDIO] = enabled }
    suspend fun setParallelDownloadingEnabled(enabled: Boolean) = edit { it[Keys.PARALLEL_DL_ENABLED] = enabled }
    suspend fun setMaxConcurrentDownloads(count: Int) = edit {
        it[Keys.MAX_CONCURRENT_DOWNLOADS] = count.coerceIn(1, 5)
    }
    suspend fun setMultiThreadedDownloadingEnabled(enabled: Boolean) = edit { it[Keys.MULTI_THREADED_DL_ENABLED] = enabled }
    suspend fun setDownloadThreadCount(count: Int) = edit {
        it[Keys.DOWNLOAD_THREAD_COUNT] = count.coerceIn(4, 8)
    }
    suspend fun setVaultGridMode(mode: VaultGridMode) = edit { it[Keys.VAULT_GRID_MODE] = mode.name }
    suspend fun setShowPublicDownloadsInMenus(show: Boolean) = edit {
        it[Keys.SHOW_PUBLIC_DOWNLOADS] = show
    }
    suspend fun setDiscreetNotifications(discreet: Boolean) = edit {
        it[Keys.DISCREET_NOTIFICATIONS] = discreet
    }

    suspend fun savePasscode(saltBase64: String, hashHex: String) = edit {
        it[Keys.PASSCODE_ENABLED] = true
        it[Keys.PASSCODE_SALT] = saltBase64
        it[Keys.PASSCODE_HASH] = hashHex
    }

    suspend fun disablePasscode() = edit {
        it[Keys.PASSCODE_ENABLED] = false
        it[Keys.PASSCODE_SALT] = ""
        it[Keys.PASSCODE_HASH] = ""
    }

    suspend fun setPasscodeScope(scope: PasscodeScope) = edit {
        it[Keys.PASSCODE_SCOPE] = scope.name
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) = edit {
        it[Keys.BIOMETRIC_ENABLED] = enabled
    }

    suspend fun setTactileHapticsEnabled(enabled: Boolean) = edit {
        it[Keys.TACTILE_HAPTICS] = enabled
    }

    suspend fun setHideRecentsContent(enabled: Boolean) = edit {
        it[Keys.HIDE_RECENTS_CONTENT] = enabled
    }

    suspend fun setShowVaultThumbnails(show: Boolean) = edit {
        it[Keys.SHOW_VAULT_THUMBNAILS] = show
    }

    suspend fun toggleSiteAdBlock(host: String) = edit { prefs ->
        val clean = normalizeHostInput(host)
        if (clean.isBlank()) return@edit
        val current = prefs[Keys.ADBLOCK_WHITELIST]?.toMutableSet() ?: mutableSetOf()
        if (clean in current) current.remove(clean) else current.add(clean)
        prefs[Keys.ADBLOCK_WHITELIST] = current
    }

    suspend fun addAdBlockWhitelistHost(host: String) = edit { prefs ->
        val clean = normalizeHostInput(host)
        if (clean.isBlank()) return@edit
        val current = prefs[Keys.ADBLOCK_WHITELIST]?.toMutableSet() ?: mutableSetOf()
        current.add(clean)
        prefs[Keys.ADBLOCK_WHITELIST] = current
    }

    suspend fun removeAdBlockWhitelistHost(host: String) = edit { prefs ->
        val clean = normalizeHostInput(host)
        val current = prefs[Keys.ADBLOCK_WHITELIST]?.toMutableSet() ?: mutableSetOf()
        current.remove(clean)
        prefs[Keys.ADBLOCK_WHITELIST] = current
    }

    suspend fun clearAdBlockWhitelist() = edit {
        it[Keys.ADBLOCK_WHITELIST] = emptySet()
    }

    suspend fun setBlockPopupsEnabled(enabled: Boolean) = edit {
        it[Keys.BLOCK_POPUPS] = enabled
    }

    suspend fun allowPopupHost(host: String) = edit { prefs ->
        val clean = normalizeHostInput(host)
        if (clean.isBlank()) return@edit
        val current = prefs[Keys.POPUP_ALLOWED_HOSTS]?.toMutableSet() ?: mutableSetOf()
        current.add(clean)
        prefs[Keys.POPUP_ALLOWED_HOSTS] = current
    }

    suspend fun removePopupAllowedHost(host: String) = edit { prefs ->
        val clean = normalizeHostInput(host)
        val current = prefs[Keys.POPUP_ALLOWED_HOSTS]?.toMutableSet() ?: mutableSetOf()
        current.remove(clean)
        prefs[Keys.POPUP_ALLOWED_HOSTS] = current
    }

    suspend fun clearPopupAllowedHosts() = edit {
        it[Keys.POPUP_ALLOWED_HOSTS] = emptySet()
    }

    suspend fun excludeDarkModeHost(host: String) = edit { prefs ->
        val clean = normalizeHostInput(host)
        if (clean.isBlank()) return@edit
        val ex = prefs[Keys.DARK_MODE_EXCLUDED]?.toMutableSet() ?: mutableSetOf()
        val fo = prefs[Keys.DARK_MODE_FORCED]?.toMutableSet() ?: mutableSetOf()
        ex.add(clean)
        fo.remove(clean)
        prefs[Keys.DARK_MODE_EXCLUDED] = ex
        prefs[Keys.DARK_MODE_FORCED] = fo
    }

    suspend fun forceDarkModeHost(host: String) = edit { prefs ->
        val clean = normalizeHostInput(host)
        if (clean.isBlank()) return@edit
        val ex = prefs[Keys.DARK_MODE_EXCLUDED]?.toMutableSet() ?: mutableSetOf()
        val fo = prefs[Keys.DARK_MODE_FORCED]?.toMutableSet() ?: mutableSetOf()
        fo.add(clean)
        ex.remove(clean)
        prefs[Keys.DARK_MODE_EXCLUDED] = ex
        prefs[Keys.DARK_MODE_FORCED] = fo
    }

    suspend fun removeDarkModeRule(host: String) = edit { prefs ->
        val clean = normalizeHostInput(host)
        val ex = prefs[Keys.DARK_MODE_EXCLUDED]?.toMutableSet() ?: mutableSetOf()
        val fo = prefs[Keys.DARK_MODE_FORCED]?.toMutableSet() ?: mutableSetOf()
        ex.remove(clean)
        fo.remove(clean)
        prefs[Keys.DARK_MODE_EXCLUDED] = ex
        prefs[Keys.DARK_MODE_FORCED] = fo
    }

    suspend fun clearDarkModeRules() = edit {
        it[Keys.DARK_MODE_EXCLUDED] = emptySet()
        it[Keys.DARK_MODE_FORCED] = emptySet()
    }

    private fun normalizeHostInput(raw: String): String {
        val trimmed = raw.trim().lowercase()
        if (trimmed.isBlank()) return ""
        val extracted = SmartUrlUtils.extractHost(trimmed)
        return extracted.ifBlank { trimmed }.removePrefix("www.").substringBefore('/').substringBefore('?')
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.settingsDataStore.edit { prefs -> block(prefs) }
    }
}
