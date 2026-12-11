package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.local.EpgProgramEntity
import com.example.data.local.HerthaDatabase
import com.example.data.local.IptvProviderEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.RecordingStatus
import com.example.data.local.UserProfileEntity
import com.example.data.network.HerthaMatchcenterData
import com.example.data.network.HerthaRepository
import com.example.data.network.IptvRepository
import com.example.data.network.LinkedStreamingPlatform
import com.example.data.network.StreamingWorlds
import com.example.data.network.BerlinWeather
import com.example.data.network.WeatherRepository
import com.example.data.network.YouTubeRepository
import com.example.data.network.YouTubeVideoItem
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.AppSettings
import com.example.data.preferences.BufferProfile
import com.example.service.StreamRecordingService
import com.example.system.AdGuardManager
import com.example.system.AdGuardVpnStatus
import com.example.system.ReleaseInfo
import com.example.system.UpdateDownloadState
import com.example.system.UpdateManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val profiles: StateFlow<List<UserProfileEntity>> = dao.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<UserProfileEntity?> = dao.observeActiveProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val providers: StateFlow<List<IptvProviderEntity>> = dao.observeProviders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChannels: StateFlow<List<ChannelEntity>> = dao.observeStreamingPlatformItems()
        .map { StreamingWorlds.filterStreamingPlatformItems(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val linkedStreamingPlatforms: StateFlow<List<LinkedStreamingPlatform>> = allChannels
        .map { StreamingWorlds.linkWithIptvDatabase(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StreamingWorlds.linkWithIptvDatabase(emptyList())
        )

    val liveChannels: StateFlow<List<ChannelEntity>> = dao.observeLiveChannels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveCategories: StateFlow<List<String>> = dao.observeLiveCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<ChannelEntity>> = dao.observeMovies()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesEpisodes: StateFlow<List<ChannelEntity>> = dao.observeSeriesEpisodes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestMedia: StateFlow<List<ChannelEntity>> = dao.observeNewestMedia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestMovies: StateFlow<List<ChannelEntity>> = dao.observeNewestMovies()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newestSeries: StateFlow<List<ChannelEntity>> = dao.observeNewestSeries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<ChannelEntity>> = dao.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyWatched: StateFlow<List<ChannelEntity>> = dao.observeRecentlyWatched()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyWatchedMedia: StateFlow<List<ChannelEntity>> = dao.observeRecentlyWatchedMedia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingEpg: StateFlow<List<EpgProgramEntity>> =
        dao.observeUpcomingEpg(System.currentTimeMillis() - 3_600_000L)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recordings: StateFlow<List<RecordingEntity>> = dao.observeRecordings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adGuardStatus: StateFlow<AdGuardVpnStatus> = settings
        .flatMapLatest { s -> adGuardManager.observeStatus(s.adGuardPackageName) }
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
        refreshBerlinWeather()
        refreshHerthaMatchcenter()
    }

    fun refreshBerlinWeather() {
        viewModelScope.launch {
            _berlinWeather.value = weatherRepo.fetchBerlinWeather()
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
        avatarKey: String = com.example.ui.components.ProfileAvatars.randomKey()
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
            dao.setChannelFavorite(channel.id, !channel.isFavorite)
        }
    }

    fun setChannelFavorite(channel: ChannelEntity, favorite: Boolean) {
        viewModelScope.launch {
            dao.setChannelFavorite(channel.id, favorite)
        }
    }

    fun markChannelWatched(channelId: Long, positionMs: Long = 0L, durationMs: Long = 0L) {
        viewModelScope.launch {
            dao.updateWatchProgress(
                channelId = channelId,
                timestamp = System.currentTimeMillis(),
                positionMs = positionMs,
                durationMs = durationMs
            )
        }
    }

    suspend fun getChannelById(id: Long): ChannelEntity? = dao.getChannelById(id)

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

    fun refreshHerthaMatchcenter() {
        viewModelScope.launch {
            _isLoadingHertha.value = true
            _herthaData.value = herthaRepo.fetchMatchcenter()
            _isLoadingHertha.value = false
        }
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
            val recent = prefs.settingsFlow.first().youTubeRecentSearches
            _youTubeVideos.value = youTubeRepo.searchOrRecommend(
                query = query,
                category = category,
                recentSearches = recent
            )
            _isLoadingYouTube.value = false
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

    fun checkForUpdates(silent: Boolean = false) {
        // Kids edition has no in-app update flow; it raises no update prompts.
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
