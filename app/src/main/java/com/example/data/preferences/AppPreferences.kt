package com.example.data.preferences

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.network.YouTubeHistoryItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** When true, TV focus animations are disabled app-wide (calmer on weak sticks). */
val LocalReduceAnimations = staticCompositionLocalOf { false }

private const val DEFAULT_UPDATE_REPO = "Hertha-Tv/herthaaigoogle-kids"
private const val LEGACY_UPDATE_REPO = "paaizone-cpu/Hertha-tv"

private val Context.dataStore by preferencesDataStore(name = "hertha_one_prefs")

enum class BufferProfile(val label: String, val minBufferMs: Int, val maxBufferMs: Int, val playbackMs: Int) {
    LOW_LATENCY("Schnellstart (Niedrige Latenz)", 2500, 12000, 1000),
    BALANCED("Ausgewogen (Fire TV Standard)", 5000, 25000, 1800),
    HIGH_STABILITY("Stabil (Großer Puffer)", 10000, 50000, 3500)
}

data class AppSettings(
    val useTextureView: Boolean = isFireTvDevice(),
    val enableDecoderFallback: Boolean = true,
    val bufferProfile: BufferProfile = BufferProfile.BALANCED,
    val githubUpdateRepo: String = DEFAULT_UPDATE_REPO,
    val customManifestUrl: String = "",
    val autoCheckUpdates: Boolean = true,
    val autoLaunchAdGuard: Boolean = false,
    val adGuardPackageName: String = "com.adguard.android",
    val showProfilePickerOnLaunch: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val autoRefreshPlaylists: Boolean = true,
    val playerEngine: String = "EXO",
    val playerZoomMode: Int = 0,
    val reduceAnimations: Boolean = false,
    val seriesRecordTitles: List<String> = emptyList(),
    val hiddenCategories: List<String> = emptyList(),
    val categoryRenames: Map<String, String> = emptyMap(),
    val parentalPin: String = "",
    val tmdbApiKey: String = "",
    val hasCompletedSetup: Boolean = false,
    val youTubeRecentSearches: List<String> = emptyList(),
    val youTubeHistory: List<YouTubeHistoryItem> = emptyList()
) {
    companion object {
        fun isFireTvDevice(): Boolean {
            val manufacturer = Build.MANUFACTURER ?: ""
            val model = Build.MODEL ?: ""
            return manufacturer.equals("Amazon", ignoreCase = true) ||
                model.startsWith("AFT", ignoreCase = true)
        }
    }
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val USE_TEXTURE_VIEW = booleanPreferencesKey("use_texture_view")
        val ENABLE_DECODER_FALLBACK = booleanPreferencesKey("enable_decoder_fallback")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val CUSTOM_MANIFEST_URL = stringPreferencesKey("custom_manifest_url")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val AUTO_LAUNCH_ADGUARD = booleanPreferencesKey("auto_launch_adguard")
        val ADGUARD_PACKAGE = stringPreferencesKey("adguard_package")
        val SHOW_PROFILE_PICKER = booleanPreferencesKey("show_profile_picker")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val AUTO_REFRESH_PLAYLISTS = booleanPreferencesKey("auto_refresh_playlists")
        val PLAYER_ENGINE = stringPreferencesKey("player_engine")
        val PLAYER_ZOOM_MODE = intPreferencesKey("player_zoom_mode")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val SERIES_RECORD_TITLES = stringPreferencesKey("series_record_titles")
        val HIDDEN_CATEGORIES = stringPreferencesKey("hidden_categories")
        val CATEGORY_RENAMES = stringPreferencesKey("category_renames")
        val PARENTAL_PIN = stringPreferencesKey("parental_pin")
        val TMDB_API_KEY = stringPreferencesKey("tmdb_api_key")
        val HAS_COMPLETED_SETUP = booleanPreferencesKey("has_completed_setup")
        val YOUTUBE_RECENT_SEARCHES = stringPreferencesKey("youtube_recent_searches")
        val YOUTUBE_HISTORY = stringPreferencesKey("youtube_history")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val rawHistory = prefs[Keys.YOUTUBE_RECENT_SEARCHES].orEmpty()
        val parsedHistory = rawHistory
            .split("||")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        AppSettings(
            useTextureView = prefs[Keys.USE_TEXTURE_VIEW] ?: AppSettings.isFireTvDevice(),
            enableDecoderFallback = prefs[Keys.ENABLE_DECODER_FALLBACK] ?: true,
            bufferProfile = prefs[Keys.BUFFER_PROFILE]
                ?.let { runCatching { BufferProfile.valueOf(it) }.getOrNull() }
                ?: BufferProfile.BALANCED,
            githubUpdateRepo = prefs[Keys.GITHUB_REPO]
                ?.takeUnless { it.equals(LEGACY_UPDATE_REPO, ignoreCase = true) }
                ?: DEFAULT_UPDATE_REPO,
            customManifestUrl = prefs[Keys.CUSTOM_MANIFEST_URL] ?: "",
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            autoLaunchAdGuard = prefs[Keys.AUTO_LAUNCH_ADGUARD] ?: false,
            adGuardPackageName = prefs[Keys.ADGUARD_PACKAGE] ?: "com.adguard.android",
            showProfilePickerOnLaunch = prefs[Keys.SHOW_PROFILE_PICKER] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
            autoRefreshPlaylists = prefs[Keys.AUTO_REFRESH_PLAYLISTS] ?: true,
            playerEngine = prefs[Keys.PLAYER_ENGINE]?.takeIf { it == "MPV" || it == "EXO" } ?: "EXO",
            playerZoomMode = prefs[Keys.PLAYER_ZOOM_MODE] ?: 0,
            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: false,
            seriesRecordTitles = prefs[Keys.SERIES_RECORD_TITLES].orEmpty().split("||").map { it.trim() }.filter { it.isNotBlank() },
            hiddenCategories = prefs[Keys.HIDDEN_CATEGORIES].orEmpty().split("||").map { it.trim() }.filter { it.isNotBlank() },
            categoryRenames = prefs[Keys.CATEGORY_RENAMES].orEmpty().split("||").mapNotNull { entry ->
                val idx = entry.indexOf('=')
                if (idx > 0) entry.substring(0, idx).trim() to entry.substring(idx + 1).trim() else null
            }.filter { it.first.isNotBlank() && it.second.isNotBlank() }.toMap(),
            parentalPin = prefs[Keys.PARENTAL_PIN] ?: "",
            tmdbApiKey = prefs[Keys.TMDB_API_KEY] ?: "",
            hasCompletedSetup = prefs[Keys.HAS_COMPLETED_SETUP] ?: false,
            youTubeRecentSearches = parsedHistory,
            youTubeHistory = parseYouTubeHistory(prefs[Keys.YOUTUBE_HISTORY].orEmpty())
        )
    }

    private fun parseYouTubeHistory(raw: String): List<YouTubeHistoryItem> =
        raw.split("||")
            .mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size >= 4) YouTubeHistoryItem(parts[0], parts[1], parts[2], parts[3]) else null
            }
            .filter { it.videoId.isNotBlank() }

    suspend fun addYouTubeHistory(item: YouTubeHistoryItem) {
        val clean = YouTubeHistoryItem(
            videoId = item.videoId.trim(),
            title = item.title.replace("|", "/").replace("\n", " ").trim(),
            channelName = item.channelName.replace("|", "/").trim(),
            thumbnailUrl = item.thumbnailUrl.trim()
        )
        if (clean.videoId.isBlank()) return
        val current = parseYouTubeHistory(context.dataStore.data.first()[Keys.YOUTUBE_HISTORY].orEmpty())
        val updated = (listOf(clean) + current.filter { it.videoId != clean.videoId }).take(24)
        val encoded = updated.joinToString("||") { listOf(it.videoId, it.title, it.channelName, it.thumbnailUrl).joinToString("|") }
        context.dataStore.edit { it[Keys.YOUTUBE_HISTORY] = encoded }
    }

    suspend fun updateUseTextureView(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_TEXTURE_VIEW] = enabled }
    }

    suspend fun updateDecoderFallback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLE_DECODER_FALLBACK] = enabled }
    }

    suspend fun updateBufferProfile(profile: BufferProfile) {
        context.dataStore.edit { it[Keys.BUFFER_PROFILE] = profile.name }
    }

    suspend fun updateUpdateChannel(repo: String, customManifestUrl: String, autoCheck: Boolean) {
        context.dataStore.edit {
            it[Keys.GITHUB_REPO] = repo.trim()
            it[Keys.CUSTOM_MANIFEST_URL] = customManifestUrl.trim()
            it[Keys.AUTO_CHECK_UPDATES] = autoCheck
        }
    }

    suspend fun updateAdGuardSettings(autoLaunch: Boolean, packageName: String) {
        context.dataStore.edit {
            it[Keys.AUTO_LAUNCH_ADGUARD] = autoLaunch
            it[Keys.ADGUARD_PACKAGE] = packageName.trim().ifBlank { "com.adguard.android" }
        }
    }

    suspend fun updateProfileSettings(showPicker: Boolean, parentalPin: String) {
        context.dataStore.edit {
            it[Keys.SHOW_PROFILE_PICKER] = showPicker
            it[Keys.PARENTAL_PIN] = parentalPin.trim()
        }
    }

    suspend fun updateAutoStartOnBoot(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
    }

    suspend fun updateAutoRefreshPlaylists(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_REFRESH_PLAYLISTS] = enabled }
    }

    suspend fun updatePlayerEngine(engine: String) {
        context.dataStore.edit { it[Keys.PLAYER_ENGINE] = if (engine == "MPV") "MPV" else "EXO" }
    }

    suspend fun updatePlayerZoomMode(mode: Int) {
        context.dataStore.edit { it[Keys.PLAYER_ZOOM_MODE] = mode.coerceIn(0, 2) }
    }

    suspend fun updateReduceAnimations(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_ANIMATIONS] = enabled }
    }

    suspend fun updateHiddenCategories(categories: List<String>) {
        val encoded = categories.map { it.replace("|", "/").trim() }.filter { it.isNotBlank() }.distinct().joinToString("||")
        context.dataStore.edit { it[Keys.HIDDEN_CATEGORIES] = encoded }
    }

    suspend fun updateCategoryRenames(renames: Map<String, String>) {
        val encoded = renames.entries
            .map { (k, v) -> k.replace("|", "/").replace("=", "/").trim() to v.replace("|", "/").trim() }
            .filter { it.first.isNotBlank() && it.second.isNotBlank() }
            .joinToString("||") { "${it.first}=${it.second}" }
        context.dataStore.edit { it[Keys.CATEGORY_RENAMES] = encoded }
    }

    suspend fun updateSeriesRecordTitles(titles: List<String>) {
        val encoded = titles.map { it.replace("|", "/").trim() }.filter { it.isNotBlank() }.distinct().joinToString("||")
        context.dataStore.edit { it[Keys.SERIES_RECORD_TITLES] = encoded }
    }

    suspend fun updateTmdbApiKey(apiKey: String) {
        context.dataStore.edit { it[Keys.TMDB_API_KEY] = apiKey.trim() }
    }

    suspend fun setSetupCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.HAS_COMPLETED_SETUP] = completed }
    }

    suspend fun addYouTubeSearch(query: String) {
        val clean = query.trim().replace("||", " ")
        if (clean.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.YOUTUBE_RECENT_SEARCHES]
                .orEmpty()
                .split("||")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + current).take(8)
            prefs[Keys.YOUTUBE_RECENT_SEARCHES] = updated.joinToString("||")
        }
    }
}
