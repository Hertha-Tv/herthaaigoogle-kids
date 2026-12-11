package com.example.ui.viewmodel

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.local.EpgProgramEntity
import com.example.data.local.HerthaDatabase
import com.example.data.local.IptvProviderEntity
import com.example.data.local.ProviderType
import com.example.data.local.ProfileFavoriteEntity
import com.example.data.local.ProfileWatchProgressEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.RecordingStatus
import com.example.data.local.UserProfileEntity
import com.example.data.network.HerthaMatchcenterData
import com.example.data.network.HerthaRepository
import com.example.data.network.IptvRepository
import com.example.data.network.HttpClientProvider
import com.example.data.network.LocalSetupServer
import com.example.data.network.OfflineDownload
import com.example.data.network.OfflineFiles
import com.example.data.network.LinkedStreamingPlatform
import com.example.data.network.StreamingWorlds
import com.example.data.network.BerlinWeather
import com.example.data.network.WeatherRepository
import com.example.data.network.YouTubeRepository
import com.example.data.network.YouTubeHistoryItem
import com.example.data.network.YouTubeVideoItem
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.AppSettings
import com.example.data.preferences.BufferProfile
import com.example.service.RecordingAlarmReceiver
import com.example.service.ReminderReceiver
import com.example.service.StreamRecordingService
import com.example.system.AdGuardManager
import com.example.system.AdGuardVpnStatus
import com.example.system.ReleaseInfo
import com.example.system.UpdateDownloadState
import com.example.system.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HerthaOneViewModel(application: Application) : AndroidViewModel(application) {

    private val db = HerthaDatabase.getInstance(application)
    private val dao = db.dao()
    private val prefs = AppPreferences(application)
    private val iptvRepo = IptvRepository(application, dao)
    private val herthaRepo = HerthaRepository()
    private val youTubeRepo = YouTubeRepository()
    private val weatherRepo = WeatherRepository()
    val adGuardManager = AdGuardManager(application)
    val updateManager = UpdateManager(application)

    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .catch { emit(AppSettings()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val profiles: StateFlow<List<UserProfileEntity>> = dao.observeProfiles()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<UserProfileEntity?> = dao.observeActiveProfile()
        .catch { emit(null) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Favorites are stored per profile; these ids drive the star flags in all lists.
    private val favoriteIds: StateFlow<Set<Long>> = activeProfile
        .flatMapLatest { profile -> dao.observeFavoriteChannelIds(profile?.id ?: -1L) }
        .catch { emit(emptyList()) }
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private fun kotlinx.coroutines.flow.Flow<List<ChannelEntity>>.withProfileFavorites(): kotlinx.coroutines.flow.Flow<List<ChannelEntity>> =
        combine(this, favoriteIds) { channels, ids ->
            channels.map { channel ->
                val fav = channel.id in ids
                if (channel.isFavorite == fav) channel else channel.copy(isFavorite = fav)
            }
        }

    val providers: StateFlow<List<IptvProviderEntity>> = dao.observeProviders()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChannels: StateFlow<List<ChannelEntity>> = dao.observeStreamingPlatformItems()
        .map { StreamingWorlds.filterStreamingPlatformItems(it) }
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val linkedStreamingPlatforms: StateFlow<List<LinkedStreamingPlatform>> = allChannels
        .map { StreamingWorlds.linkWithIptvDatabase(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StreamingWorlds.linkWithIptvDatabase(emptyList())
        )

    val liveChannels: StateFlow<List<ChannelEntity>> = dao.observeLiveChannels()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveCategories: StateFlow<List<String>> = dao.observeLiveCategories()
        .combine(settings) { raw, s ->
            StreamingWorlds.sortedCategories(raw)
                .filter { it !in s.hiddenCategories }
                .map { s.categoryRenames[it] ?: it }
        }
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<ChannelEntity>> = dao.observeMovies()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesEpisodes: StateFlow<List<ChannelEntity>> = dao.observeSeriesEpisodes()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<String>> = combine(movies, seriesEpisodes, liveChannels) { m, s, l ->
        StreamingWorlds.sortedCategories(m.map { it.groupTitle } + s.map { it.groupTitle } + l.map { it.groupTitle })
    }.catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestMedia: StateFlow<List<ChannelEntity>> = dao.observeNewestMedia()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestMovies: StateFlow<List<ChannelEntity>> = dao.observeNewestMovies()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestSeries: StateFlow<List<ChannelEntity>> = dao.observeNewestSeries()
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<ChannelEntity>> = activeProfile
        .flatMapLatest { profile -> dao.observeFavoriteChannels(profile?.id ?: -1L) }
        .map { list -> list.map { it.copy(isFavorite = true) } }
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyWatched: StateFlow<List<ChannelEntity>> = activeProfile
        .flatMapLatest { profile ->
            val pid = profile?.id ?: -1L
            dao.observeRecentlyWatchedForProfile(pid).map { list ->
                list.map { ch ->
                    val prog = dao.getProfileProgress(pid, ch.id)
                    if (prog != null) ch.copy(resumePositionMs = prog.resumePositionMs, durationMs = prog.durationMs) else ch
                }
            }
        }
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyWatchedMedia: StateFlow<List<ChannelEntity>> = activeProfile
        .flatMapLatest { profile ->
            val pid = profile?.id ?: -1L
            dao.observeRecentlyWatchedMediaForProfile(pid).map { list ->
                list.map { ch ->
                    val prog = dao.getProfileProgress(pid, ch.id)
                    if (prog != null) ch.copy(resumePositionMs = prog.resumePositionMs, durationMs = prog.durationMs) else ch
                }
            }
        }
        .withProfileFavorites()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingEpg: StateFlow<List<EpgProgramEntity>> =
        dao.observeUpcomingEpg(System.currentTimeMillis() - 3_600_000L)
            .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recordings: StateFlow<List<RecordingEntity>> = dao.observeRecordings()
        .catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adGuardStatus: StateFlow<AdGuardVpnStatus> = settings
        .flatMapLatest { s -> adGuardManager.observeStatus(s.adGuardPackageName) }
        .catch { emit(AdGuardVpnStatus()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdGuardVpnStatus())

    private val _showProfilePicker = MutableStateFlow(false)
    val showProfilePicker: StateFlow<Boolean> = _showProfilePicker.asStateFlow()

    private val _showSetupWizard = MutableStateFlow(false)
    val showSetupWizard: StateFlow<Boolean> = _showSetupWizard.asStateFlow()

    private val _selectedHomeCategory = MutableStateFlow("Alle")
    val selectedHomeCategory: StateFlow<String> = _selectedHomeCategory.asStateFlow()

    private val _herthaData = MutableStateFlow<HerthaMatchcenterData?>(null)
    val herthaData: StateFlow<HerthaMatchcenterData?> = _herthaData.asStateFlow()

    private val _isLoadingHertha = MutableStateFlow(false)
    val isLoadingHertha: StateFlow<Boolean> = _isLoadingHertha.asStateFlow()

    private val _youTubeQuery = MutableStateFlow("")
    val youTubeQuery: StateFlow<String> = _youTubeQuery.asStateFlow()

    private val _youTubeCategory = MutableStateFlow("Empfohlen")
    val youTubeCategory: StateFlow<String> = _youTubeCategory.asStateFlow()

    private val _youTubeVideos = MutableStateFlow<List<YouTubeVideoItem>>(emptyList())
    val youTubeVideos: StateFlow<List<YouTubeVideoItem>> = _youTubeVideos.asStateFlow()

    val seriesRecordTitles: StateFlow<List<String>> = settings
        .map { it.seriesRecordTitles }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleSeriesRecording(title: String) {
        viewModelScope.launch {
            val current = prefs.settingsFlow.first().seriesRecordTitles
            val updated = if (title in current) {
                _bannerMessage.value = "Serien-Aufnahme für \u201E$title\u201C deaktiviert"
                current - title
            } else {
                _bannerMessage.value = "Serien-Aufnahme für \u201E$title\u201C aktiviert"
                current + title
            }
            prefs.updateSeriesRecordTitles(updated)
        }
    }

    val hiddenCategories: StateFlow<List<String>> = settings
        .map { it.hiddenCategories }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryRenames: StateFlow<Map<String, String>> = settings
        .map { it.categoryRenames }
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun setCategoryHidden(category: String, hidden: Boolean) {
        viewModelScope.launch {
            val current = prefs.settingsFlow.first().hiddenCategories
            val updated = if (hidden) current + category else current - category
            prefs.updateHiddenCategories(updated)
            _bannerMessage.value = if (hidden) "Kategorie \u201E$category\u201C ausgeblendet" else "Kategorie \u201E$category\u201C sichtbar"
        }
    }

    fun renameCategory(original: String, newName: String) {
        viewModelScope.launch {
            val current = prefs.settingsFlow.first().categoryRenames
            val trimmed = newName.trim()
            prefs.updateCategoryRenames(if (trimmed.isBlank()) current - original else current + (original to trimmed))
            _bannerMessage.value = "Kategorie umbenannt"
        }
    }

    private val _offlineDownloads = MutableStateFlow<List<OfflineDownload>>(emptyList())
    val offlineDownloads: StateFlow<List<OfflineDownload>> = _offlineDownloads.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<Long, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<Long, Float>> = _downloadProgress.asStateFlow()

    private suspend fun refreshOfflineDownloads() {
        val context = getApplication<Application>()
        val files = OfflineFiles.dir(context).listFiles()?.filter { it.isFile } ?: emptyList()
        _offlineDownloads.value = files.mapNotNull { file ->
            val id = file.nameWithoutExtension.toLongOrNull() ?: return@mapNotNull null
            val channel = dao.getChannelById(id)
            OfflineDownload(id, channel?.name ?: "Titel $id", file, file.length())
        }
    }

    fun downloadForOffline(channel: ChannelEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val context = getApplication<Application>()
                if (OfflineFiles.find(context, channel.id) != null) {
                    _bannerMessage.value = "Bereits heruntergeladen: ${channel.name}"
                    refreshOfflineDownloads()
                    return@runCatching
                }
                val target = OfflineFiles.fileFor(context, channel.id, channel.streamUrl)
                val request = okhttp3.Request.Builder().url(channel.streamUrl).build()
                HttpClientProvider.client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Leere Antwort")
                    val total = body.contentLength()
                    body.byteStream().use { input ->
                        target.outputStream().use { out ->
                            val buffer = ByteArray(8192)
                            var read: Int
                            var doneBytes = 0L
                            while (input.read(buffer).also { read = it } != -1) {
                                out.write(buffer, 0, read)
                                doneBytes += read
                                if (total > 0) {
                                    _downloadProgress.value = _downloadProgress.value + (channel.id to doneBytes.toFloat() / total)
                                }
                            }
                        }
                    }
                }
                _downloadProgress.value = _downloadProgress.value - channel.id
                refreshOfflineDownloads()
                _bannerMessage.value = "Heruntergeladen: ${channel.name}"
            }.onFailure {
                _downloadProgress.value = _downloadProgress.value - channel.id
                if (it is kotlinx.coroutines.CancellationException) throw it
                _bannerMessage.value = "Download fehlgeschlagen: ${it.message}"
            }
        }
    }

    fun deleteOfflineDownload(channelId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val context = getApplication<Application>()
                OfflineFiles.find(context, channelId)?.delete()
                refreshOfflineDownloads()
                _bannerMessage.value = "Offline-Datei gelöscht"
            }
        }
    }

    val youTubeHistory: StateFlow<List<YouTubeHistoryItem>> = settings
        .map { it.youTubeHistory }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _youTubeHistoryRecommendations = MutableStateFlow<List<YouTubeVideoItem>>(emptyList())
    val youTubeHistoryRecommendations: StateFlow<List<YouTubeVideoItem>> = _youTubeHistoryRecommendations.asStateFlow()

    private val localSetupServer = LocalSetupServer { fields -> handleLocalSetupSubmit(fields) }
    private val _localSetupUrl = MutableStateFlow<String?>(null)
    val localSetupUrl: StateFlow<String?> = _localSetupUrl.asStateFlow()

    private fun handleLocalSetupSubmit(fields: Map<String, String>) {
        val name = fields["name"]?.ifBlank { "Mein IPTV" } ?: "Mein IPTV"
        when (fields["type"]) {
            "xtream" -> importXtream(name, fields["url"].orEmpty(), fields["username"].orEmpty(), fields["password"].orEmpty())
            "stalker" -> importStalker(name, fields["url"].orEmpty(), fields["mac"].orEmpty())
            else -> importM3uUrl(name, fields["url"].orEmpty(), fields["epg"].orEmpty())
        }
    }

    private val _isLoadingYouTube = MutableStateFlow(false)
    val isLoadingYouTube: StateFlow<Boolean> = _isLoadingYouTube.asStateFlow()

    private val _releaseInfo = MutableStateFlow<ReleaseInfo?>(null)
    val releaseInfo: StateFlow<ReleaseInfo?> = _releaseInfo.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateStatusMessage = MutableStateFlow<String?>(null)
    val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

    private val _downloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val downloadState: StateFlow<UpdateDownloadState> = _downloadState.asStateFlow()

    private val _multiviewChannels = MutableStateFlow<List<ChannelEntity>>(emptyList())
    val multiviewChannels: StateFlow<List<ChannelEntity>> = _multiviewChannels.asStateFlow()

    private val _berlinWeather = MutableStateFlow<BerlinWeather?>(null)
    val berlinWeather: StateFlow<BerlinWeather?> = _berlinWeather.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            iptvRepo.ensureInitialData()
            val existingProfiles = dao.observeProfiles().first()
            if (existingProfiles.isEmpty()) {
                iptvRepo.ensureDefaultProfile()
            }
            val currentSettings = prefs.settingsFlow.first()
            // Beim jedem Start der App nach dem Profil fragen
            _showProfilePicker.value = true
            if (!currentSettings.hasCompletedSetup) {
                _showSetupWizard.value = true
            }
            if (currentSettings.autoLaunchAdGuard) {
                val vpn = adGuardManager.readCurrentStatus(currentSettings.adGuardPackageName)
                if (!vpn.isVpnActive && vpn.isAdGuardInstalled) {
                    adGuardManager.launchAdGuardOrVpnSettings(currentSettings.adGuardPackageName)
                }
            }
            if (currentSettings.autoCheckUpdates) {
                checkForUpdates(silent = true)
            }
            // Recommendations load separately so network delays cannot hold up the local TV catalog.
            launch {
                _isLoadingYouTube.value = true
                try {
                    _youTubeVideos.value = youTubeRepo.searchOrRecommend(
                        query = "",
                        category = "Empfohlen",
                        recentSearches = currentSettings.youTubeRecentSearches
                    )
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                } finally {
                    _isLoadingYouTube.value = false
                }
            }
            // Keep the first screen responsive: catalog enrichment and remote recommendations
            // must never delay local IPTV data becoming visible.
            launch {
                runCatching {
                    val currentMedia = (
                        dao.observeRecentlyWatchedMedia().first() +
                            dao.observeNewestMedia().first()
                        ).distinctBy { it.id }
                    iptvRepo.enrichMissingMetadata(currentMedia)
                }
            }
        }
        // Background housekeeping: bound EPG retention, drop orphaned per-profile
        // rows, and auto-refresh playlists that are older than a day.
        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                dao.deleteOldEpg(now - 86_400_000L)
                dao.deleteFutureEpg(now + 2 * 86_400_000L)
                dao.deleteOrphanProfileFavorites()
                dao.deleteOrphanProfileProgress()
                refreshOfflineDownloads()
                // Series recording: schedule upcoming EPG programmes matching configured titles.
                val seriesTitles = prefs.settingsFlow.first().seriesRecordTitles
                if (seriesTitles.isNotEmpty()) {
                    val liveByEpgId = dao.getLiveChannelsOnce().associateBy { it.epgChannelId }
                    dao.observeUpcomingEpg(now).first()
                        .filter { it.startTimeMillis in (now + 1) until (now + 7 * 86_400_000L) }
                        .forEach { prog ->
                            val ch = liveByEpgId[prog.epgChannelId] ?: return@forEach
                            val names = listOf(ch.seriesName, ch.name)
                            val matches = seriesTitles.any { t -> names.any { n -> n.contains(t, ignoreCase = true) || t.contains(n, ignoreCase = true) } }
                            if (matches && dao.findScheduledRecording(prog.title, prog.startTimeMillis) == null) {
                                scheduleTimedRecording(ch, prog)
                            }
                        }
                }
                if (prefs.settingsFlow.first().autoRefreshPlaylists) {
                    dao.getProvidersOnce()
                        .filter { it.isEnabled && now - it.lastSyncMillis > 86_400_000L }
                        .forEach { provider -> runCatching { iptvRepo.refreshProvider(provider) } }
                }
            }
        }
        runCatching {
            localSetupServer.start()
            _localSetupUrl.value = localSetupServer.url
        }
        viewModelScope.launch { runCatching { refreshYouTubeHistoryRecommendations() } }
        refreshBerlinWeather()
        refreshHerthaMatchcenter()
    }

    fun refreshBerlinWeather() {
        viewModelScope.launch {
            // A failed weather request must never crash the app (Fire TV sticks restart on crash).
            runCatching { _berlinWeather.value = weatherRepo.fetchBerlinWeather() }
        }
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun selectHomeCategory(category: String) {
        _selectedHomeCategory.value = category
    }

    fun openProfilePicker() {
        _showProfilePicker.value = true
    }

    fun closeProfilePicker() {
        _showProfilePicker.value = false
    }

    fun openSetupWizard() {
        _showSetupWizard.value = true
    }

    fun closeSetupWizard(markCompleted: Boolean = true) {
        _showSetupWizard.value = false
        if (markCompleted) {
            viewModelScope.launch {
                prefs.setSetupCompleted(true)
            }
        }
    }

    fun selectProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            dao.setActiveProfile(profile.id)
            prefs.updateUseTextureView(profile.useTextureView)
            _showProfilePicker.value = false
            _bannerMessage.value = "Profil aktiv: ${profile.name}"
        }
    }

    fun createProfile(
        name: String,
        pinCode: String,
        useTextureView: Boolean,
        avatarKey: String = com.example.ui.components.ProfileAvatars.randomKey(),
        defaultLanguage: String = "Alle"
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val colors = listOf(0xFF005CA9, 0xFF1E88E5, 0xFF1FD18B, 0xFFFFB020, 0xFFE53935)
            val newId = dao.insertProfile(
                UserProfileEntity(
                    name = name.trim(),
                    avatarColorHex = colors.random(),
                    avatarKey = avatarKey,
                    pinCode = pinCode.trim(),
                    defaultLanguage = defaultLanguage.takeIf { it == "Alle" || it == "Deutsch" || it == "Polnisch" } ?: "Alle",
                    isActive = true,
                    useTextureView = useTextureView
                )
            )
            dao.setActiveProfile(newId)
            _showProfilePicker.value = false
            _bannerMessage.value = "Profil '${name.trim()}' erstellt"
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            dao.deleteProfileFavorites(profileId)
            dao.deleteProfileProgress(profileId)
            dao.deleteProfile(profileId)
            val remaining = profiles.value
            if (remaining.isNotEmpty()) {
                dao.setActiveProfile(remaining.first().id)
            }
            _bannerMessage.value = "Profil gelöscht"
        }
    }

    fun updateActiveProfileAvatar(avatarKey: String) {
        viewModelScope.launch {
            val active = activeProfile.value ?: profiles.value.firstOrNull() ?: return@launch
            dao.updateProfileAvatar(active.id, avatarKey)
            _bannerMessage.value = "Profilbild aktualisiert"
        }
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            val profileId = activeProfile.value?.id ?: return@launch
            if (channel.isFavorite) {
                dao.deleteProfileFavorite(profileId, channel.id)
            } else {
                dao.insertProfileFavorite(ProfileFavoriteEntity(profileId, channel.id))
            }
        }
    }

    fun setChannelFavorite(channel: ChannelEntity, favorite: Boolean) {
        viewModelScope.launch {
            val profileId = activeProfile.value?.id ?: return@launch
            if (favorite) {
                dao.insertProfileFavorite(ProfileFavoriteEntity(profileId, channel.id))
            } else {
                dao.deleteProfileFavorite(profileId, channel.id)
            }
        }
    }

    fun markChannelWatched(channelId: Long, positionMs: Long = 0L, durationMs: Long = 0L) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            dao.updateWatchProgress(
                channelId = channelId,
                timestamp = now,
                positionMs = positionMs,
                durationMs = durationMs
            )
            val profileId = activeProfile.value?.id ?: return@launch
            val existing = dao.getProfileProgress(profileId, channelId)
            val resume = when {
                durationMs > 60000 && positionMs >= durationMs - 60000 -> 0L
                durationMs > 0 && durationMs <= 60000 && positionMs >= durationMs * 0.95 -> 0L
                positionMs > 0 -> positionMs
                else -> existing?.resumePositionMs ?: 0L
            }
            dao.upsertProfileProgress(
                ProfileWatchProgressEntity(
                    profileId = profileId,
                    channelId = channelId,
                    resumePositionMs = resume,
                    durationMs = if (durationMs > 0) durationMs else existing?.durationMs ?: 0L,
                    lastWatchedMillis = now
                )
            )
        }
    }

    suspend fun getChannelById(id: Long): ChannelEntity? = dao.getChannelById(id)

    /** Channel with the active profile's resume position applied (for the player). */
    suspend fun getChannelForPlayer(id: Long): ChannelEntity? {
        val channel = dao.getChannelById(id) ?: return null
        val profileId = activeProfile.value?.id ?: return channel
        val progress = dao.getProfileProgress(profileId, id) ?: return channel
        return channel.copy(
            resumePositionMs = progress.resumePositionMs,
            durationMs = progress.durationMs
        )
    }

    fun ensureMultiviewSeeded(desiredCount: Int = 2) {
        val current = _multiviewChannels.value
        val available = StreamingWorlds.sortLiveChannelsForTvMenu(liveChannels.value)
        if (available.isEmpty()) return
        if (current.size >= desiredCount) return
        val updated = current.toMutableList()
        for (ch in available) {
            if (updated.size >= desiredCount) break
            if (updated.none { it.id == ch.id }) {
                updated.add(ch)
            }
        }
        _multiviewChannels.value = updated.take(4)
    }

    fun addToMultiview(channel: ChannelEntity) {
        val current = _multiviewChannels.value.toMutableList()
        if (current.any { it.id == channel.id }) {
            _bannerMessage.value = "${channel.name} ist bereits im Multiview"
            return
        }
        if (current.size >= 4) {
            current.removeAt(0)
        }
        current.add(channel)
        _multiviewChannels.value = current
        _bannerMessage.value = "${channel.name} zum Multiview hinzugefügt (${current.size}/4)"
    }

    fun removeFromMultiview(channelId: Long) {
        _multiviewChannels.value = _multiviewChannels.value.filterNot { it.id == channelId }
    }

    fun setMultiviewSlot(index: Int, channel: ChannelEntity) {
        val available = StreamingWorlds.sortLiveChannelsForTvMenu(liveChannels.value)
        val list = _multiviewChannels.value.toMutableList()
        while (list.size <= index) {
            val filler = available.firstOrNull { cand -> list.none { it.id == cand.id } } ?: channel
            list.add(filler)
        }
        list[index] = channel
        _multiviewChannels.value = list.take(4)
    }

    fun startRecording(channel: ChannelEntity, durationMinutes: Int = 60) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val durationMs = durationMinutes.coerceIn(5, 240) * 60_000L
            val recId = dao.insertRecording(
                RecordingEntity(
                    channelName = channel.name,
                    programTitle = "Aufnahme: ${channel.name}",
                    streamUrl = channel.streamUrl,
                    status = RecordingStatus.RECORDING,
                    startTimeMillis = now,
                    endTimeMillis = now + durationMs
                )
            )
            StreamRecordingService.start(
                context = getApplication(),
                recordingId = recId,
                channelName = channel.name,
                streamUrl = channel.streamUrl,
                durationMs = durationMs
            )
            _bannerMessage.value = "Aufnahme gestartet: ${channel.name}"
        }
    }

    fun stopRecording(recordingId: Long) {
        StreamRecordingService.stop(getApplication(), recordingId)
        _bannerMessage.value = "Aufnahme wird gestoppt…"
    }

    fun deleteRecording(recording: RecordingEntity) {
        viewModelScope.launch {
            if (recording.filePath.isNotBlank()) {
                runCatching { java.io.File(recording.filePath).delete() }
            }
            dao.deleteRecording(recording.id)
        }
    }

    private fun scheduleAlarm(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val alarmManager = getApplication<Application>().getSystemService(AlarmManager::class.java) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }.onFailure {
            runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent) }
        }
    }

    fun scheduleProgramReminder(channel: ChannelEntity, program: EpgProgramEntity) {
        viewModelScope.launch {
            val trigger = program.startTimeMillis - 120_000L
            if (trigger <= System.currentTimeMillis()) {
                _bannerMessage.value = "Diese Sendung läuft bereits"
                return@launch
            }
            val context = getApplication<Application>()
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_CHANNEL_NAME, channel.name)
                putExtra(ReminderReceiver.EXTRA_PROGRAM_TITLE, program.title)
            }
            val requestCode = (channel.id * 31 + program.startTimeMillis).toInt()
            val pendingIntent = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleAlarm(trigger, pendingIntent)
            _bannerMessage.value = "Erinnerung an \u201E${program.title}\u201C um ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.GERMANY).format(java.util.Date(program.startTimeMillis))} Uhr"
        }
    }

    fun scheduleTimedRecording(channel: ChannelEntity, program: EpgProgramEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (program.endTimeMillis <= now) {
                _bannerMessage.value = "Diese Sendung ist bereits vorbei"
                return@launch
            }
            val start = maxOf(program.startTimeMillis, now)
            val end = program.endTimeMillis
            val recId = dao.insertRecording(
                RecordingEntity(
                    channelName = channel.name,
                    programTitle = program.title,
                    streamUrl = channel.streamUrl,
                    status = RecordingStatus.SCHEDULED,
                    startTimeMillis = start,
                    endTimeMillis = end
                )
            )
            val context = getApplication<Application>()
            val startIntent = Intent(context, RecordingAlarmReceiver::class.java).apply {
                putExtra(RecordingAlarmReceiver.EXTRA_MODE, RecordingAlarmReceiver.MODE_START)
                putExtra(StreamRecordingService.EXTRA_RECORDING_ID, recId)
                putExtra(RecordingAlarmReceiver.EXTRA_CHANNEL_NAME, channel.name)
                putExtra(RecordingAlarmReceiver.EXTRA_STREAM_URL, channel.streamUrl)
                putExtra(RecordingAlarmReceiver.EXTRA_DURATION_MS, end - start)
            }
            val stopIntent = Intent(context, RecordingAlarmReceiver::class.java).apply {
                putExtra(RecordingAlarmReceiver.EXTRA_MODE, RecordingAlarmReceiver.MODE_STOP)
                putExtra(StreamRecordingService.EXTRA_RECORDING_ID, recId)
            }
            scheduleAlarm(
                start,
                PendingIntent.getBroadcast(context, (recId * 2).toInt(), startIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            scheduleAlarm(
                end,
                PendingIntent.getBroadcast(context, (recId * 2 + 1).toInt(), stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            _bannerMessage.value = "Aufnahme geplant: \u201E${program.title}\u201C"
        }
    }

    fun refreshHerthaMatchcenter() {
        viewModelScope.launch {
            _isLoadingHertha.value = true
            try {
                _herthaData.value = herthaRepo.fetchMatchcenter()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            } finally {
                _isLoadingHertha.value = false
            }
        }
    }

    fun exportBackup() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val profiles = dao.observeProfiles().first()
                val providers = dao.getProvidersOnce()
                val favorites = dao.getAllProfileFavorites()
                val progress = dao.getAllProfileProgress()
                val channelById = dao.getBackupChannels().associateBy { it.id }
                val profileNames = profiles.associate { it.id to it.name }

                val root = org.json.JSONObject()
                root.put("app", "HomeTV")
                root.put("version", 1)
                root.put("exportedAt", System.currentTimeMillis())

                val profilesArr = org.json.JSONArray()
                profiles.forEach { p ->
                    profilesArr.put(org.json.JSONObject().apply {
                        put("name", p.name)
                        put("pinCode", p.pinCode)
                        put("avatarKey", p.avatarKey)
                        put("avatarColorHex", p.avatarColorHex)
                        put("useTextureView", p.useTextureView)
                        put("defaultLanguage", p.defaultLanguage)
                    })
                }
                root.put("profiles", profilesArr)

                val providersArr = org.json.JSONArray()
                providers.forEach { p ->
                    providersArr.put(org.json.JSONObject().apply {
                        put("name", p.name)
                        put("type", p.type.name)
                        put("url", p.url)
                        put("username", p.username)
                        put("password", p.password)
                        put("macAddress", p.macAddress)
                        put("epgUrl", p.epgUrl)
                    })
                }
                root.put("providers", providersArr)

                val currentSettings = prefs.settingsFlow.first()
                root.put("settings", org.json.JSONObject().apply {
                    put("parentalPin", currentSettings.parentalPin)
                    put("bufferProfile", currentSettings.bufferProfile.name)
                    put("playerEngine", currentSettings.playerEngine)
                    put("autoRefreshPlaylists", currentSettings.autoRefreshPlaylists)
                    put("reduceAnimations", currentSettings.reduceAnimations)
                    put("autoStartOnBoot", currentSettings.autoStartOnBoot)
                })

                val favObj = org.json.JSONObject()
                favorites.forEach { fav ->
                    val profileName = profileNames[fav.profileId] ?: return@forEach
                    val streamUrl = channelById[fav.channelId]?.streamUrl ?: return@forEach
                    val arr = favObj.optJSONArray(profileName) ?: org.json.JSONArray()
                    arr.put(streamUrl)
                    favObj.put(profileName, arr)
                }
                root.put("favorites", favObj)

                val progObj = org.json.JSONObject()
                progress.forEach { pr ->
                    val profileName = profileNames[pr.profileId] ?: return@forEach
                    val streamUrl = channelById[pr.channelId]?.streamUrl ?: return@forEach
                    val arr = progObj.optJSONArray(profileName) ?: org.json.JSONArray()
                    arr.put(org.json.JSONObject().apply {
                        put("streamUrl", streamUrl)
                        put("resumePositionMs", pr.resumePositionMs)
                        put("durationMs", pr.durationMs)
                        put("lastWatchedMillis", pr.lastWatchedMillis)
                    })
                    progObj.put(profileName, arr)
                }
                root.put("progress", progObj)

                val context = getApplication<Application>()
                val dir = context.getExternalFilesDir(null) ?: context.cacheDir
                val file = java.io.File(dir, "hometv-backup.json")
                file.writeText(root.toString(2))
                _bannerMessage.value = "Backup gespeichert: ${file.name} (${profiles.size} Profile, ${providers.size} Anbieter)"
            }.onFailure { _bannerMessage.value = "Backup fehlgeschlagen: ${it.message}" }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val context = getApplication<Application>()
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                    ?: error("Datei nicht lesbar")
                val root = org.json.JSONObject(text)

                val profilesArr = root.optJSONArray("profiles") ?: org.json.JSONArray()
                val nameToNewId = mutableMapOf<String, Long>()
                dao.observeProfiles().first().forEach { nameToNewId[it.name] = it.id }
                for (i in 0 until profilesArr.length()) {
                    val o = profilesArr.getJSONObject(i)
                    val name = o.optString("name").ifBlank { "Profil ${i + 1}" }
                    if (nameToNewId.containsKey(name)) continue
                    val newId = dao.insertProfile(
                        UserProfileEntity(
                            name = name,
                            avatarColorHex = o.optLong("avatarColorHex", 0xFF005CA9),
                            avatarKey = o.optString("avatarKey", "bear"),
                            pinCode = o.optString("pinCode", ""),
                            useTextureView = o.optBoolean("useTextureView", true),
                            defaultLanguage = o.optString("defaultLanguage", "Alle")
                        )
                    )
                    nameToNewId[name] = newId
                }

                val providersArr = root.optJSONArray("providers") ?: org.json.JSONArray()
                val existingProviders = dao.getProvidersOnce()
                var addedProviders = 0
                for (i in 0 until providersArr.length()) {
                    val o = providersArr.getJSONObject(i)
                    val name = o.optString("name")
                    val url = o.optString("url")
                    if (existingProviders.any { it.url == url && it.name == name }) continue
                    val type = runCatching { ProviderType.valueOf(o.optString("type", "M3U")) }.getOrDefault(ProviderType.M3U)
                    dao.insertProvider(
                        IptvProviderEntity(
                            name = name,
                            type = type,
                            url = url,
                            username = o.optString("username"),
                            password = o.optString("password"),
                            macAddress = o.optString("macAddress"),
                            epgUrl = o.optString("epgUrl")
                        )
                    )
                    addedProviders++
                }

                val channelByUrl = dao.getAllChannelsOnce().associateBy { it.streamUrl }
                var favCount = 0
                val favObj = root.optJSONObject("favorites") ?: org.json.JSONObject()
                favObj.keys().forEach { profileName ->
                    val pid = nameToNewId[profileName] ?: return@forEach
                    val arr = favObj.optJSONArray(profileName) ?: return@forEach
                    for (j in 0 until arr.length()) {
                        val ch = channelByUrl[arr.optString(j)] ?: continue
                        dao.insertProfileFavorite(ProfileFavoriteEntity(pid, ch.id))
                        favCount++
                    }
                }

                var progCount = 0
                val progObj = root.optJSONObject("progress") ?: org.json.JSONObject()
                progObj.keys().forEach { profileName ->
                    val pid = nameToNewId[profileName] ?: return@forEach
                    val arr = progObj.optJSONArray(profileName) ?: return@forEach
                    for (j in 0 until arr.length()) {
                        val o = arr.optJSONObject(j) ?: continue
                        val ch = channelByUrl[o.optString("streamUrl")] ?: continue
                        dao.upsertProfileProgress(
                            ProfileWatchProgressEntity(
                                profileId = pid,
                                channelId = ch.id,
                                resumePositionMs = o.optLong("resumePositionMs"),
                                durationMs = o.optLong("durationMs"),
                                lastWatchedMillis = o.optLong("lastWatchedMillis")
                            )
                        )
                        progCount++
                    }
                }

                root.optJSONObject("settings")?.let { s ->
                    runCatching { BufferProfile.valueOf(s.optString("bufferProfile")) }.getOrNull()?.let { prefs.updateBufferProfile(it) }
                    prefs.updatePlayerEngine(s.optString("playerEngine", "EXO"))
                    prefs.updateAutoRefreshPlaylists(s.optBoolean("autoRefreshPlaylists", true))
                    prefs.updateReduceAnimations(s.optBoolean("reduceAnimations", false))
                    prefs.updateAutoStartOnBoot(s.optBoolean("autoStartOnBoot", false))
                    prefs.updateProfileSettings(prefs.settingsFlow.first().showProfilePickerOnLaunch, s.optString("parentalPin", ""))
                }
                _bannerMessage.value = "Backup importiert: $addedProviders Anbieter, $favCount Favoriten, $progCount Fortschritte"
            }.onFailure { _bannerMessage.value = "Import fehlgeschlagen: ${it.message}" }
        }
    }

    private fun backupDatabaseBeforeUpdate() {
        runCatching {
            val context = getApplication<Application>()
            val dbFile = context.getDatabasePath("hertha_one_db")
            val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
            val dir = java.io.File(context.getExternalFilesDir(null) ?: context.cacheDir, "backups/db-$stamp")
            dir.mkdirs()
            listOf("", "-wal", "-shm").forEach { suffix ->
                val src = java.io.File(dbFile.path + suffix)
                if (src.exists()) src.copyTo(java.io.File(dir, src.name), overwrite = true)
            }
        }
    }

    suspend fun findTrailer(item: ChannelEntity): YouTubeVideoItem? = runCatching {
        val query = "${item.name} ${item.releaseYear} Trailer".trim()
        youTubeRepo.searchVideos(query, "Empfohlen").firstOrNull()
    }.getOrNull()

    fun recordYouTubeWatch(video: YouTubeVideoItem) {
        viewModelScope.launch {
            prefs.addYouTubeHistory(
                YouTubeHistoryItem(video.videoId, video.title, video.channelName, video.thumbnailUrl)
            )
            refreshYouTubeHistoryRecommendations()
        }
    }

    private suspend fun refreshYouTubeHistoryRecommendations() {
        val history = prefs.settingsFlow.first().youTubeHistory
        if (history.isEmpty()) {
            _youTubeHistoryRecommendations.value = emptyList()
            return
        }
        val terms = history
            .flatMap { listOf(it.channelName, it.title) }
            .map { it.lowercase() }
            .flatMap { it.split(Regex("[^\\p{L}0-9 ]")) }
            .map { it.trim() }
            .filter { it.length > 3 }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
        val query = terms.joinToString(" ").ifBlank { "Empfohlen" }
        val watchedIds = history.mapTo(mutableSetOf()) { it.videoId }
        _youTubeHistoryRecommendations.value = runCatching {
            youTubeRepo.searchOrRecommend(query, "Empfohlen", emptyList())
        }.getOrDefault(emptyList())
            .filter { it.videoId !in watchedIds }
            .take(12)
    }

    fun updateYouTubeQuery(query: String) {
        _youTubeQuery.value = query
    }

    fun searchYouTube(query: String = _youTubeQuery.value, category: String = _youTubeCategory.value) {
        _youTubeQuery.value = query
        _youTubeCategory.value = category
        viewModelScope.launch {
            _isLoadingYouTube.value = true
            if (query.isNotBlank()) {
                prefs.addYouTubeSearch(query)
            }
            try {
                val recent = prefs.settingsFlow.first().youTubeRecentSearches
                _youTubeVideos.value = youTubeRepo.searchOrRecommend(
                    query = query,
                    category = category,
                    recentSearches = recent
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            } finally {
                _isLoadingYouTube.value = false
            }
        }
    }

    fun importM3uUrl(name: String, url: String, epgUrl: String) {
        viewModelScope.launch {
            _bannerMessage.value = "Importiere M3U-Playlist…"
            iptvRepo.importM3uFromUrl(name, url, epgUrl)
                .onSuccess { count -> _bannerMessage.value = "$count Einträge erfolgreich importiert!" }
                .onFailure { err -> _bannerMessage.value = "Fehler: ${err.message}" }
        }
    }

    fun importM3uFile(name: String, uri: Uri) {
        viewModelScope.launch {
            _bannerMessage.value = "Lese lokale M3U-Datei…"
            iptvRepo.importM3uFromUri(name, uri)
                .onSuccess { count -> _bannerMessage.value = "$count Einträge aus Datei importiert!" }
                .onFailure { err -> _bannerMessage.value = "Fehler: ${err.message}" }
        }
    }

    fun importXtream(name: String, server: String, user: String, pass: String) {
        viewModelScope.launch {
            _bannerMessage.value = "Verbinde mit Xtream-Codes-Server…"
            iptvRepo.importXtreamAccount(name, server, user, pass)
                .onSuccess { count -> _bannerMessage.value = "Xtream: $count Kanäle/VODs geladen!" }
                .onFailure { err -> _bannerMessage.value = "Xtream-Fehler: ${err.message}" }
        }
    }

    fun importStalker(name: String, portalUrl: String, mac: String) {
        viewModelScope.launch {
            _bannerMessage.value = "Verbinde mit Stalker-Portal…"
            iptvRepo.importStalkerPortal(name, portalUrl, mac)
                .onSuccess { count -> _bannerMessage.value = "Stalker: $count Sender geladen!" }
                .onFailure { err -> _bannerMessage.value = "Stalker-Fehler: ${err.message}" }
        }
    }

    fun importEpgUrl(epgUrl: String) {
        viewModelScope.launch {
            _bannerMessage.value = "Lade XMLTV-EPG…"
            iptvRepo.importXmlTvFromUrl(epgUrl)
                .onSuccess { count -> _bannerMessage.value = "$count EPG-Sendungen importiert!" }
                .onFailure { err -> _bannerMessage.value = "EPG-Fehler: ${err.message}" }
        }
    }

    fun refreshProvider(provider: IptvProviderEntity) {
        viewModelScope.launch {
            _bannerMessage.value = "Aktualisiere ${provider.name}…"
            iptvRepo.refreshProvider(provider)
                .onSuccess { count -> _bannerMessage.value = "${provider.name}: $count Einträge aktualisiert" }
                .onFailure { err -> _bannerMessage.value = "Aktualisierung fehlgeschlagen: ${err.message}" }
        }
    }

    fun deleteProvider(providerId: Long) {
        viewModelScope.launch {
            iptvRepo.deleteProvider(providerId)
            _bannerMessage.value = "Anbieter entfernt"
        }
    }

    fun launchAdGuard() {
        val ok = adGuardManager.launchAdGuardOrVpnSettings(settings.value.adGuardPackageName)
        if (!ok) {
            _bannerMessage.value = "VPN-Einstellungen konnten nicht geöffnet werden."
        }
    }

    fun openVpnSettings() {
        if (!adGuardManager.openVpnSettings()) {
            _bannerMessage.value = "Dieses Fire-TV-Gerät bietet keinen direkten VPN-Einstellungsbildschirm."
        }
    }

    fun savePlayerSettings(useTextureView: Boolean, decoderFallback: Boolean, bufferProfile: BufferProfile) {
        viewModelScope.launch {
            prefs.updateUseTextureView(useTextureView)
            prefs.updateDecoderFallback(decoderFallback)
            prefs.updateBufferProfile(bufferProfile)
            activeProfile.value?.let { p ->
                dao.updateProfile(p.copy(useTextureView = useTextureView))
            }
            _bannerMessage.value = "Player-Einstellungen gespeichert"
        }
    }

    fun saveUpdateChannelSettings(repo: String, customManifestUrl: String, autoCheck: Boolean) {
        viewModelScope.launch {
            prefs.updateUpdateChannel(repo, customManifestUrl, autoCheck)
            _bannerMessage.value = "Update-Kanal gespeichert"
        }
    }

    fun saveAdGuardSettings(autoLaunch: Boolean, packageName: String) {
        viewModelScope.launch {
            prefs.updateAdGuardSettings(autoLaunch, packageName)
            _bannerMessage.value = "AdGuard-/VPN-Einstellungen gespeichert"
        }
    }

    fun saveProfileSettings(showPicker: Boolean, parentalPin: String) {
        viewModelScope.launch {
            prefs.updateProfileSettings(showPicker, parentalPin)
            _bannerMessage.value = "Profil- & Kindersicherungs-Einstellungen gespeichert"
        }
    }

    fun saveAutoStartOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateAutoStartOnBoot(enabled)
            _bannerMessage.value = if (enabled) {
                "Fire-TV Autostart aktiviert"
            } else {
                "Fire-TV Autostart deaktiviert"
            }
        }
    }

    fun saveAutoRefreshPlaylists(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateAutoRefreshPlaylists(enabled)
            _bannerMessage.value = if (enabled) {
                "Automatische Playlist-Aktualisierung aktiviert"
            } else {
                "Automatische Playlist-Aktualisierung deaktiviert"
            }
        }
    }

    fun savePlayerEngine(engine: String) {
        viewModelScope.launch {
            prefs.updatePlayerEngine(engine)
            _bannerMessage.value = if (engine == "MPV") {
                "Player-Engine: MPV (FFmpeg)"
            } else {
                "Player-Engine: ExoPlayer"
            }
        }
    }

    fun saveReduceAnimations(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateReduceAnimations(enabled)
            _bannerMessage.value = if (enabled) {
                "Weniger Animationen aktiviert"
            } else {
                "Animationen aktiviert"
            }
        }
    }

    fun savePlayerZoomMode(mode: Int) {
        viewModelScope.launch {
            prefs.updatePlayerZoomMode(mode)
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (com.example.BuildConfig.IS_KIDS) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            if (!silent) _updateStatusMessage.value = "Suche nach HomeTV-Updates…"
            val current = prefs.settingsFlow.first()
            updateManager.checkForUpdate(current.githubUpdateRepo, current.customManifestUrl)
                .onSuccess { info ->
                    _releaseInfo.value = info
                    _updateStatusMessage.value = if (info.isUpdateAvailable) {
                        "Neue Version ${info.versionName} verfügbar!"
                    } else {
                        "HomeTV ${com.example.BuildConfig.VERSION_NAME} ist aktuell."
                    }
                }
                .onFailure { err ->
                    if (!silent) {
                        _updateStatusMessage.value = err.message ?: "Update-Prüfung fehlgeschlagen."
                    }
                }
            _isCheckingUpdate.value = false
        }
    }

    fun downloadLatestUpdate() {
        if (com.example.BuildConfig.IS_KIDS) return
        val info = _releaseInfo.value ?: return
        _downloadState.value = UpdateDownloadState.Idle
        viewModelScope.launch {
            try {
                updateManager.downloadApk(info).collect { state ->
                    _downloadState.value = state
                    if (state is UpdateDownloadState.ReadyToInstall) {
                        requestUpdateInstallation(state)
                    }
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _downloadState.value = UpdateDownloadState.Failed(
                    error.message ?: "APK-Download fehlgeschlagen."
                )
            }
        }
    }

    fun installDownloadedUpdate() {
        val ready = _downloadState.value as? UpdateDownloadState.ReadyToInstall ?: return
        requestUpdateInstallation(ready)
    }

    private fun requestUpdateInstallation(ready: UpdateDownloadState.ReadyToInstall) {
        if (!updateManager.canRequestPackageInstalls()) {
            _bannerMessage.value = "Bitte HomeTV einmalig die Installation unbekannter Apps erlauben."
            updateManager.openInstallPermissionSettings()
            return
        }
        backupDatabaseBeforeUpdate()
        if (!updateManager.launchApkInstaller(ready.apkFile)) {
            _bannerMessage.value = "Installationsdialog konnte nicht gestartet werden."
        }
    }

    fun findMatchingLiveChannelsForHertha(): List<ChannelEntity> {
        val keywords = listOf("sky", "sport", "bundesliga", "ard", "erste", "zdf", "rtl", "nitro", "dazn", "hertha")
        return liveChannels.value.filter { ch ->
            val hay = "${ch.name} ${ch.groupTitle}".lowercase()
            keywords.any { hay.contains(it) }
        }.ifEmpty { liveChannels.value.take(4) }
    }
}
