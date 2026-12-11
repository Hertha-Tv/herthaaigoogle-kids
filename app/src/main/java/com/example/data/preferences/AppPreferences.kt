package com.example.data.preferences

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
    val parentalPin: String = "",
    val tmdbApiKey: String = "",
    val hasCompletedSetup: Boolean = false,
    val youTubeRecentSearches: List<String> = emptyList()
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
        val PARENTAL_PIN = stringPreferencesKey("parental_pin")
        val TMDB_API_KEY = stringPreferencesKey("tmdb_api_key")
        val HAS_COMPLETED_SETUP = booleanPreferencesKey("has_completed_setup")
        val YOUTUBE_RECENT_SEARCHES = stringPreferencesKey("youtube_recent_searches")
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
            parentalPin = prefs[Keys.PARENTAL_PIN] ?: "",
            tmdbApiKey = prefs[Keys.TMDB_API_KEY] ?: "",
            hasCompletedSetup = prefs[Keys.HAS_COMPLETED_SETUP] ?: false,
            youTubeRecentSearches = parsedHistory
        )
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
