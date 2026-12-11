package com.example

import androidx.compose.foundation.layout.Arrangement
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.TvFilterChip
import com.example.ui.theme.AmberGold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.ChannelEntity
import com.example.ui.navigation.HerthaRoute
import com.example.ui.screens.HerthaMatchcenterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.MediaLibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfilePickerOverlay
import com.example.ui.screens.RecordingsMultiviewScreen
import com.example.ui.screens.SettingsUpdatesScreen
import com.example.ui.screens.SetupWizardOverlay
import com.example.ui.screens.YouTubePlayerScreen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.HomeTvSplashOverlay
import com.example.ui.components.ProfileAvatarBadge
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaBorderSubtle
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaFocusGlow
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.HomeTvTheme
import com.example.ui.viewmodel.HerthaOneViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

private data class NavTab(
    val label: String,
    val icon: ImageVector,
    val route: HerthaRoute,
    val testTag: String
)

fun returnToFireTvMenu(context: Context) {
    val pm = context.packageManager
    val packages = listOf(
        "com.amazon.tv.launcher",
        "com.amazon.firehomelauncher",
        "com.amazon.tv.settings.v2",
        "com.amazon.device.settings"
    )
    for (pkg in packages) {
        val launchIntent = pm.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            return
        }
    }
    try {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val resolveInfos = pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val otherLauncher = resolveInfos.firstOrNull { it.activityInfo.packageName != context.packageName }
        if (otherLauncher != null) {
            val explicitIntent = Intent().apply {
                component = ComponentName(otherLauncher.activityInfo.packageName, otherLauncher.activityInfo.name)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(explicitIntent)
            return
        }
    } catch (_: Exception) {}

    try {
        val settingsIntent = Intent(Settings.ACTION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(settingsIntent)
    } catch (_: Exception) {}
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HomeTvTheme {
                HerthaOneApp()
            }
        }
    }
}

@Composable
fun HerthaOneApp(viewModel: HerthaOneViewModel = viewModel()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val showProfilePicker by viewModel.showProfilePicker.collectAsStateWithLifecycle()
    val showSetupWizard by viewModel.showSetupWizard.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val linkedStreamingPlatforms by viewModel.linkedStreamingPlatforms.collectAsStateWithLifecycle()
    val liveChannels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val liveCategories by viewModel.liveCategories.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()
    val seriesEpisodes by viewModel.seriesEpisodes.collectAsStateWithLifecycle()
    val newestMovies by viewModel.newestMovies.collectAsStateWithLifecycle()
    val newestSeries by viewModel.newestSeries.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recentlyWatchedMedia by viewModel.recentlyWatchedMedia.collectAsStateWithLifecycle()
    val upcomingEpg by viewModel.upcomingEpg.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val adGuardStatus by viewModel.adGuardStatus.collectAsStateWithLifecycle()
    val berlinWeather by viewModel.berlinWeather.collectAsStateWithLifecycle()
    val herthaData by viewModel.herthaData.collectAsStateWithLifecycle()
    val isLoadingHertha by viewModel.isLoadingHertha.collectAsStateWithLifecycle()
    val youTubeQuery by viewModel.youTubeQuery.collectAsStateWithLifecycle()
    val youTubeCategory by viewModel.youTubeCategory.collectAsStateWithLifecycle()
    val youTubeVideos by viewModel.youTubeVideos.collectAsStateWithLifecycle()
    val offlineDownloads by viewModel.offlineDownloads.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val hiddenCategories by viewModel.hiddenCategories.collectAsStateWithLifecycle()
    val categoryRenames by viewModel.categoryRenames.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val localSetupUrl by viewModel.localSetupUrl.collectAsStateWithLifecycle()
    val seriesRecordTitles by viewModel.seriesRecordTitles.collectAsStateWithLifecycle()
    val isLoadingYouTube by viewModel.isLoadingYouTube.collectAsStateWithLifecycle()
    val releaseInfo by viewModel.releaseInfo.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val multiviewChannels by viewModel.multiviewChannels.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1450L)
        showSplash = false
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val isFullScreenPlayer = currentDest?.hasRoute<HerthaRoute.Player>() == true ||
        currentDest?.hasRoute<HerthaRoute.YouTubePlayer>() == true

    val navTabs = remember {
        if (BuildConfig.IS_KIDS) {
            // Simplified kids edition: start, live TV, movies and series only.
            listOf(
                NavTab("Home", Icons.Default.Home, HerthaRoute.Home, "nav_home"),
                NavTab("Suche", Icons.Default.Search, HerthaRoute.Search, "nav_search"),
                NavTab("Live-TV", Icons.Default.LiveTv, HerthaRoute.LiveTv, "nav_live_tv"),
                NavTab("Filme", Icons.Default.Movie, HerthaRoute.Movies, "nav_movies"),
                NavTab("Serien", Icons.Default.Tv, HerthaRoute.Series, "nav_series")
            )
        } else {
            listOf(
                NavTab("Home", Icons.Default.Home, HerthaRoute.Home, "nav_home"),
                NavTab("Live-TV", Icons.Default.LiveTv, HerthaRoute.LiveTv, "nav_live_tv"),
                NavTab("Filme", Icons.Default.Movie, HerthaRoute.Movies, "nav_movies"),
                NavTab("Serien", Icons.Default.Tv, HerthaRoute.Series, "nav_series"),
                NavTab("Multiview", Icons.Default.GridView, HerthaRoute.RecordingsMultiview, "nav_multiview"),
                NavTab("Einstellungen", Icons.Default.Settings, HerthaRoute.Settings, "nav_settings"),
                NavTab("Hertha", Icons.Default.SportsSoccer, HerthaRoute.HerthaMatchcenter, "nav_hertha")
            )
        }
    }

    val navigateTab: (HerthaRoute) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(HerthaRoute.Home) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Kids edition: full settings are not reachable; parents re-open the setup wizard instead.
    val openSettings: () -> Unit = {
        if (BuildConfig.IS_KIDS) viewModel.openSetupWizard() else navigateTab(HerthaRoute.Settings)
    }

    val playChannel: (ChannelEntity) -> Unit = { ch ->
        navController.navigate(
            HerthaRoute.Player(
                channelId = ch.id,
                directUrl = ch.streamUrl,
                title = ch.name
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = HerthaAbyss,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isFullScreenPlayer && !isWideScreen) {
                        Surface(
                            color = HerthaNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                navTabs.forEach { tab ->
                                    val selected = currentDest?.hasRoute(tab.route::class) == true
                                    TvFilterChip(
                                        label = tab.label,
                                        icon = tab.icon,
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }

                                TvFilterChip(
                                    label = "Fire TV",
                                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                                    selected = false,
                                    onClick = { returnToFireTvMenu(context) },
                                    modifier = Modifier.testTag("nav_bottom_return_firetv")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isFullScreenPlayer) {
                                Modifier
                            } else {
                                Modifier
                                    .padding(innerPadding)
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                            }
                        )
                ) {
                    if (!isFullScreenPlayer && isWideScreen) {
                        NavigationRail(
                            containerColor = HerthaNavy,
                            header = {
                                if (!BuildConfig.IS_KIDS) {
                                    ProfileAvatarBadge(
                                        avatarKey = activeProfile?.avatarKey,
                                        onClick = viewModel::openProfilePicker,
                                        size = 38.dp,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        testTag = "rail_profile_picker_button"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                navTabs.forEach { tab ->
                                    val selected = currentDest?.hasRoute(tab.route::class) == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = HerthaWhite,
                                            selectedTextColor = HerthaSkyAccent,
                                            indicatorColor = HerthaRoyalBlue,
                                            unselectedIconColor = HerthaTextMuted,
                                            unselectedTextColor = HerthaTextMuted
                                        ),
                                        modifier = Modifier
                                            .padding(vertical = 2.dp)
                                            .testTag(tab.testTag)
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                NavigationRailItem(
                                    selected = false,
                                    onClick = { returnToFireTvMenu(context) },
                                    icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Fire TV") },
                                    label = {
                                        Text(
                                            text = "Fire TV",
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = HerthaWhite,
                                        unselectedIconColor = AmberGold,
                                        unselectedTextColor = AmberGold
                                    ),
                                    modifier = Modifier
                                        .padding(vertical = 2.dp)
                                        .testTag("nav_return_firetv")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = HerthaRoute.Home,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        composable<HerthaRoute.Home> {
                            HomeScreen(
                                activeProfile = activeProfile,
                                adGuardStatus = adGuardStatus,
                                berlinWeather = berlinWeather,
                                linkedStreamingPlatforms = linkedStreamingPlatforms,
                                allIptvItems = allChannels,
                                liveChannels = liveChannels,
                                favorites = favorites,
                                recentlyWatchedMedia = recentlyWatchedMedia,
                                newestMovies = newestMovies,
                                newestSeries = newestSeries,
                                upcomingEpg = upcomingEpg,
                                herthaData = herthaData,
                                matchingHerthaChannels = viewModel.findMatchingLiveChannelsForHertha(),
                                youTubeQuery = youTubeQuery,
                                youTubeCategory = youTubeCategory,
                                youTubeRecentSearches = settings.youTubeRecentSearches,
                                youTubeVideos = youTubeVideos,
                                isLoadingYouTube = isLoadingYouTube,
                                onPlayChannel = playChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenLiveTv = { navigateTab(HerthaRoute.LiveTv) },
                                onOpenHerthaMatchcenter = { navigateTab(HerthaRoute.HerthaMatchcenter) },
                                onOpenMediaLibrary = { navigateTab(HerthaRoute.MediaLibrary) },
                                onOpenMovies = { navigateTab(HerthaRoute.Movies) },
                                onOpenSeries = { navigateTab(HerthaRoute.Series) },
                                onReturnToFireTv = { returnToFireTvMenu(context) },
                                onOpenSettings = openSettings,
                                onSwitchProfile = viewModel::openProfilePicker,
                                onLaunchAdGuard = viewModel::launchAdGuard,
                                onYouTubeQueryChange = viewModel::updateYouTubeQuery,
                                onYouTubeSearch = { q, cat -> viewModel.searchYouTube(q, cat) },
                                onPlayYouTubeVideo = { video ->
                                    navController.navigate(
                                        HerthaRoute.YouTubePlayer(
                                            videoId = video.videoId,
                                            title = video.title,
                                            channelName = video.channelName
                                        )
                                    )
                                }
                            )
                        }

                        composable<HerthaRoute.LiveTv> {
                            LiveTvScreen(
                                channels = liveChannels,
                                categories = liveCategories,
                                upcomingEpg = upcomingEpg,
                                isWideScreen = isWideScreen,
                                onPlayChannel = playChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onStartRecording = { ch -> viewModel.startRecording(ch) },
                                onAddToMultiview = viewModel::addToMultiview,
                                onScheduleReminder = viewModel::scheduleProgramReminder,
                                onScheduleRecording = viewModel::scheduleTimedRecording
                            )
                        }

                        composable<HerthaRoute.HerthaMatchcenter> {
                            HerthaMatchcenterScreen(
                                data = herthaData,
                                isLoading = isLoadingHertha,
                                matchingChannels = viewModel.findMatchingLiveChannelsForHertha(),
                                onRefresh = viewModel::refreshHerthaMatchcenter,
                                onPlayChannel = playChannel
                            )
                        }

                        composable<HerthaRoute.Movies> {
                            MediaLibraryScreen(
                                movies = movies,
                                seriesEpisodes = seriesEpisodes,
                                favorites = favorites,
                                mediaMode = "MOVIES",
                                onPlayItem = playChannel,
                                defaultLanguage = activeProfile?.defaultLanguage ?: "Alle",
                                seriesRecordTitles = seriesRecordTitles,
                                onToggleSeriesRecording = viewModel::toggleSeriesRecording,
                                hiddenCategories = hiddenCategories,
                                categoryRenames = categoryRenames,
                                offlineDownloads = offlineDownloads,
                                downloadProgress = downloadProgress,
                                onDownloadOffline = viewModel::downloadForOffline,
                                onDeleteOffline = viewModel::deleteOfflineDownload,
                                onPlayTrailer = { item ->
                                    scope.launch {
                                        val video = viewModel.findTrailer(item)
                                        if (video != null) {
                                            viewModel.recordYouTubeWatch(video)
                                            navController.navigate(HerthaRoute.YouTubePlayer(video.videoId, video.title, video.channelName))
                                        }
                                    }
                                },
                                onOpenSettings = openSettings
                            )
                        }

                        composable<HerthaRoute.Series> {
                            MediaLibraryScreen(
                                movies = movies,
                                seriesEpisodes = seriesEpisodes,
                                favorites = favorites,
                                mediaMode = "SERIES",
                                onPlayItem = playChannel,
                                defaultLanguage = activeProfile?.defaultLanguage ?: "Alle",
                                seriesRecordTitles = seriesRecordTitles,
                                onToggleSeriesRecording = viewModel::toggleSeriesRecording,
                                hiddenCategories = hiddenCategories,
                                categoryRenames = categoryRenames,
                                offlineDownloads = offlineDownloads,
                                downloadProgress = downloadProgress,
                                onDownloadOffline = viewModel::downloadForOffline,
                                onDeleteOffline = viewModel::deleteOfflineDownload,
                                onPlayTrailer = { item ->
                                    scope.launch {
                                        val video = viewModel.findTrailer(item)
                                        if (video != null) {
                                            viewModel.recordYouTubeWatch(video)
                                            navController.navigate(HerthaRoute.YouTubePlayer(video.videoId, video.title, video.channelName))
                                        }
                                    }
                                },
                                onOpenSettings = openSettings
                            )
                        }

                        composable<HerthaRoute.MediaLibrary> {
                            MediaLibraryScreen(
                                movies = movies,
                                seriesEpisodes = seriesEpisodes,
                                favorites = favorites,
                                mediaMode = "ALL",
                                onPlayItem = playChannel,
                                defaultLanguage = activeProfile?.defaultLanguage ?: "Alle",
                                seriesRecordTitles = seriesRecordTitles,
                                onToggleSeriesRecording = viewModel::toggleSeriesRecording,
                                hiddenCategories = hiddenCategories,
                                categoryRenames = categoryRenames,
                                offlineDownloads = offlineDownloads,
                                downloadProgress = downloadProgress,
                                onDownloadOffline = viewModel::downloadForOffline,
                                onDeleteOffline = viewModel::deleteOfflineDownload,
                                onPlayTrailer = { item ->
                                    scope.launch {
                                        val video = viewModel.findTrailer(item)
                                        if (video != null) {
                                            viewModel.recordYouTubeWatch(video)
                                            navController.navigate(HerthaRoute.YouTubePlayer(video.videoId, video.title, video.channelName))
                                        }
                                    }
                                },
                                onOpenSettings = openSettings
                            )
                        }

                        composable<HerthaRoute.RecordingsMultiview> {
                            RecordingsMultiviewScreen(
                                liveChannels = liveChannels,
                                multiviewChannels = multiviewChannels,
                                recordings = recordings,
                                offlineDownloads = offlineDownloads,
                                useTextureView = settings.useTextureView,
                                onEnsureMultiviewSeeded = viewModel::ensureMultiviewSeeded,
                                onSetMultiviewSlot = viewModel::setMultiviewSlot,
                                onRemoveFromMultiview = viewModel::removeFromMultiview,
                                onPlayFullscreen = playChannel,
                                onStartRecording = { ch -> viewModel.startRecording(ch) },
                                onStopRecording = viewModel::stopRecording,
                                onPlayRecordingFile = { url, title ->
                                    navController.navigate(
                                        HerthaRoute.Player(
                                            channelId = -1L,
                                            directUrl = url,
                                            title = title
                                        )
                                    )
                                },
                                onDeleteRecording = viewModel::deleteRecording,
                                onDeleteOffline = viewModel::deleteOfflineDownload,
                                onPlayOffline = { dl ->
                                    navController.navigate(
                                        HerthaRoute.Player(
                                            channelId = -1L,
                                            directUrl = "file://${dl.file.absolutePath}",
                                            title = dl.name
                                        )
                                    )
                                }
                            )
                        }

                        composable<HerthaRoute.Settings> {
                            SettingsUpdatesScreen(
                                settings = settings,
                                activeProfile = activeProfile,
                                providers = providers,
                                adGuardStatus = adGuardStatus,
                                releaseInfo = releaseInfo,
                                isCheckingUpdate = isCheckingUpdate,
                                updateStatusMessage = updateStatusMessage,
                                downloadState = downloadState,
                                onCheckUpdates = { viewModel.checkForUpdates(silent = false) },
                                onDownloadUpdate = viewModel::downloadLatestUpdate,
                                onInstallUpdate = viewModel::installDownloadedUpdate,
                                onSaveUpdateChannel = viewModel::saveUpdateChannelSettings,
                                onImportM3uUrl = viewModel::importM3uUrl,
                                onImportM3uFile = viewModel::importM3uFile,
                                onImportXtream = viewModel::importXtream,
                                onImportStalker = viewModel::importStalker,
                                onImportEpgUrl = viewModel::importEpgUrl,
                                onRefreshProvider = viewModel::refreshProvider,
                                onDeleteProvider = viewModel::deleteProvider,
                                onSavePlayerSettings = viewModel::savePlayerSettings,
                                onSaveAdGuardSettings = viewModel::saveAdGuardSettings,
                                onLaunchAdGuard = viewModel::launchAdGuard,
                                onOpenVpnSettings = viewModel::openVpnSettings,
                                onSaveProfileSettings = viewModel::saveProfileSettings,
                                onSelectProfileAvatar = viewModel::updateActiveProfileAvatar,
                                onSaveAutoStartOnBoot = viewModel::saveAutoStartOnBoot,
                                onSaveAutoRefreshPlaylists = viewModel::saveAutoRefreshPlaylists,
                                onSavePlayerEngine = viewModel::savePlayerEngine,
                                onSaveReduceAnimations = viewModel::saveReduceAnimations,
                                setupUrl = localSetupUrl,
                                onExportBackup = viewModel::exportBackup,
                                onImportBackup = viewModel::importBackup,
                                allCategories = allCategories,
                                hiddenCategories = hiddenCategories,
                                categoryRenames = categoryRenames,
                                onToggleCategoryHidden = viewModel::setCategoryHidden,
                                onRenameCategory = viewModel::renameCategory,
                                onOpenProfilePicker = viewModel::openProfilePicker,
                                onOpenSetupWizard = viewModel::openSetupWizard
                            )
                        }

                        composable<HerthaRoute.Search> {
                            GlobalSearchScreen(
                                liveChannels = liveChannels,
                                movies = movies,
                                seriesEpisodes = seriesEpisodes,
                                favorites = favorites,
                                defaultLanguage = activeProfile?.defaultLanguage ?: "Alle",
                                onPlayItem = playChannel
                            )
                        }

                        composable<HerthaRoute.Player> { backStack ->
                            val args = backStack.toRoute<HerthaRoute.Player>()
                            val loadedChannel by produceState<ChannelEntity?>(
                                initialValue = liveChannels.firstOrNull { it.id == args.channelId },
                                key1 = args.channelId
                            ) {
                                if (args.channelId > 0) {
                                    value = viewModel.getChannelById(args.channelId)
                                }
                            }
                            PlayerScreen(
                                initialChannel = loadedChannel,
                                directUrl = args.directUrl,
                                directTitle = args.title,
                                allLiveChannels = liveChannels,
                                recordings = recordings,
                                offlineDownloads = offlineDownloads,
                                settings = settings,
                                onProgressSaved = viewModel::markChannelWatched,
                                onStartRecording = { ch -> viewModel.startRecording(ch) },
                                onStopRecording = viewModel::stopRecording,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<HerthaRoute.YouTubePlayer> { backStack ->
                            val args = backStack.toRoute<HerthaRoute.YouTubePlayer>()
                            YouTubePlayerScreen(
                                videoId = args.videoId,
                                title = args.title,
                                channelName = args.channelName,
                                onBackToHome = {
                                    navController.popBackStack(HerthaRoute.Home, inclusive = false)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showProfilePicker && !BuildConfig.IS_KIDS) {
            ProfilePickerOverlay(
                profiles = profiles,
                onSelectProfile = viewModel::selectProfile,
                onCreateProfile = viewModel::createProfile,
                onDeleteProfile = viewModel::deleteProfile,
                onDismiss = viewModel::closeProfilePicker
            )
        }

        if (showSetupWizard) {
            SetupWizardOverlay(
                settings = settings,
                profiles = profiles,
                providers = providers,
                adGuardStatus = adGuardStatus,
                onCreateProfile = { name, pin, tex, avatar ->
                    viewModel.createProfile(name, pin, tex, avatar, "Alle")
                },
                onImportM3uUrl = viewModel::importM3uUrl,
                onImportM3uFile = viewModel::importM3uFile,
                onImportXtream = viewModel::importXtream,
                onImportStalker = viewModel::importStalker,
                onSaveAdGuardSettings = viewModel::saveAdGuardSettings,
                onSaveAutoStartOnBoot = viewModel::saveAutoStartOnBoot,
                onLaunchAdGuard = viewModel::launchAdGuard,
                onFinish = { viewModel.closeSetupWizard(markCompleted = true) }
            )
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            HomeTvSplashOverlay(onDismiss = { showSplash = false })
        }
    }
}
