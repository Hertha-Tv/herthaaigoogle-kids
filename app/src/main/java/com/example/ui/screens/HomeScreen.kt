package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.local.EpgProgramEntity
import com.example.data.local.UserProfileEntity
import com.example.data.network.BerlinWeather
import com.example.data.network.ChannelLanguage
import com.example.data.network.HerthaMatchcenterData
import com.example.data.network.LinkedStreamingPlatform
import com.example.data.network.StreamingWorlds
import com.example.data.network.YouTubeVideoItem
import com.example.system.AdGuardVpnStatus
import com.example.ui.components.FlexibleSplitBar
import com.example.ui.components.ProfileAvatarBadge
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaSurfaceElevated
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.YouTubeRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    activeProfile: UserProfileEntity?,
    adGuardStatus: AdGuardVpnStatus,
    berlinWeather: BerlinWeather?,
    linkedStreamingPlatforms: List<LinkedStreamingPlatform>,
    allIptvItems: List<ChannelEntity>,
    liveChannels: List<ChannelEntity>,
    favorites: List<ChannelEntity>,
    recentlyWatchedMedia: List<ChannelEntity>,
    newestMovies: List<ChannelEntity>,
    newestSeries: List<ChannelEntity>,
    upcomingEpg: List<EpgProgramEntity>,
    herthaData: HerthaMatchcenterData?,
    matchingHerthaChannels: List<ChannelEntity>,
    youTubeQuery: String,
    youTubeCategory: String,
    youTubeRecentSearches: List<String>,
    youTubeVideos: List<YouTubeVideoItem>,
    isLoadingYouTube: Boolean,
    onPlayChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onOpenLiveTv: () -> Unit,
    onOpenHerthaMatchcenter: () -> Unit,
    onOpenMediaLibrary: () -> Unit,
    onOpenMovies: () -> Unit = onOpenMediaLibrary,
    onOpenSeries: () -> Unit = onOpenMediaLibrary,
    onOpenSettings: () -> Unit,
    onSwitchProfile: () -> Unit,
    onLaunchAdGuard: () -> Unit,
    onYouTubeQueryChange: (String) -> Unit,
    onYouTubeSearch: (String, String) -> Unit,
    onPlayYouTubeVideo: (YouTubeVideoItem) -> Unit,
    onReturnToFireTv: () -> Unit = {}
) {
    val primaryFocusRequester = remember { FocusRequester() }
    val homeListState = rememberLazyListState()
    val firstStreamingPlatformId = linkedStreamingPlatforms.firstOrNull()?.spec?.id
    var activeStreamingMenuPlatformId by remember { mutableStateOf<String?>(null) }
    var showFavoritePickerDialog by remember { mutableStateOf(false) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var homeLanguage by remember(activeProfile?.id) { mutableStateOf(activeProfile?.defaultLanguage ?: "Alle") }

    LaunchedEffect(firstStreamingPlatformId) {
        homeListState.scrollToItem(0)
        if (firstStreamingPlatformId != null) {
            delay(100L)
            runCatching { primaryFocusRequester.requestFocus() }
        }
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val clockFormatter = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }
    val dateFormatter = remember { SimpleDateFormat("EEE, dd.MM.yyyy", Locale.GERMANY) }

    val favoriteLiveChannels = remember(favorites) {
        favorites.filter { it.contentType == ContentType.LIVE }
    }

    val homeMovies = remember(newestMovies, homeLanguage) {
        newestMovies.filter { item ->
            when (homeLanguage) {
                "Deutsch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.GERMAN
                "Polnisch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.POLISH
                else -> true
            }
        }
    }

    val homeSeries = remember(newestSeries, homeLanguage) {
        newestSeries.filter { item ->
            when (homeLanguage) {
                "Deutsch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.GERMAN
                "Polnisch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.POLISH
                else -> true
            }
        }
    }

    val selectedPlatform = remember(linkedStreamingPlatforms, activeStreamingMenuPlatformId) {
        linkedStreamingPlatforms.firstOrNull { it.spec.id == activeStreamingMenuPlatformId }
    }

    val featuredHerthaMatch = remember(herthaData) {
        val matches = herthaData?.matches.orEmpty()
        matches.firstOrNull { it.isLive }
            ?: matches.lastOrNull { !it.isFinished }
            ?: matches.firstOrNull()
    }

    LazyColumn(
        state = homeListState,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HerthaAbyss, HerthaNavy, HerthaAbyss)
                )
            ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // HEADER: Left = HomeTV Logo & Name | Right = Flexible FlowRow (AdGuard VPN + Uhrzeit, Datum & Wetter Berlin)
        item {
            FlexibleSplitBar(
                minSplitWidth = 640.dp,
                startContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.hometv_logo),
                            contentDescription = "HomeTV",
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column {
                            Text(
                                text = if (BuildConfig.IS_KIDS) "HomeTV Kinder" else "HomeTV",
                                style = MaterialTheme.typography.headlineMedium,
                                color = HerthaWhite
                            )
                            Text(
                                text = "Smart TV · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = HerthaSkyAccent
                            )
                        }
                    }
                },
                endContent = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!BuildConfig.IS_KIDS) {
                        TvActionButton(
                            label = if (adGuardStatus.isVpnActive) {
                                "AdGuard VPN Aktiv"
                            } else if (adGuardStatus.isAdGuardInstalled) {
                                "AdGuard (Aus)"
                            } else {
                                "VPN Prüfen"
                            },
                            icon = Icons.Default.Shield,
                            selected = adGuardStatus.isVpnActive,
                            accentColor = if (adGuardStatus.isVpnActive) PitchEmerald.copy(alpha = 0.28f) else LiveRed.copy(alpha = 0.22f),
                            onClick = onLaunchAdGuard,
                            testTag = "home_adguard_button"
                        )
                        }

                        Surface(
                            color = HerthaSurface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = clockFormatter.format(Date(currentTimeMillis)),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = HerthaWhite
                                    )
                                    Text(
                                        text = dateFormatter.format(Date(currentTimeMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaTextMuted
                                    )
                                }
                                if (!BuildConfig.IS_KIDS) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if ((berlinWeather?.weatherCode ?: 0) <= 1) Icons.Default.WbSunny else Icons.Default.Cloud,
                                        contentDescription = "Wetter Berlin",
                                        tint = AmberGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = if (berlinWeather != null) "${berlinWeather.temperatureC}°C" else "Berlin",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = HerthaWhite
                                        )
                                        Text(
                                            text = berlinWeather?.conditionLabel ?: "Lade…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HerthaSkyAccent
                                        )
                                    }
                                }
                                }
                            }
                        }

                        TvActionButton(
                            label = "Fire TV",
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            compact = true,
                            accentColor = AmberGold,
                            onClick = onReturnToFireTv,
                            testTag = "home_top_return_firetv"
                        )

                        if (!BuildConfig.IS_KIDS) {
                        ProfileAvatarBadge(
                            avatarKey = activeProfile?.avatarKey,
                            onClick = onSwitchProfile,
                            size = 36.dp,
                            testTag = "home_profile_avatar_btn"
                        )
                        }
                    }
                }
            )
        }

        // 1. IPTV STREAMINGDIENSTE mit Original-Logos -> Klick öffnet Menü der verfügbaren IPTV-Möglichkeiten
        // (hidden in the simplified kids edition)
        if (!BuildConfig.IS_KIDS) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "IPTV Streamingdienste",
                    subtitle = "Klick öffnet das IPTV-Auswahlmenü für den jeweiligen Anbieter",
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(linkedStreamingPlatforms, key = { it.spec.id }) { platform ->
                        TvFocusCard(
                            onClick = { activeStreamingMenuPlatformId = platform.spec.id },
                            modifier = Modifier.width(210.dp).then(
                                if (platform.spec.id == firstStreamingPlatformId) Modifier.focusRequester(primaryFocusRequester) else Modifier
                            ),
                            containerColor = HerthaSurface,
                            testTag = "streaming_world_${platform.spec.id}"
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(platform.spec.logoResId),
                                    contentDescription = platform.spec.displayName,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = platform.spec.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = platform.spec.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (platform.matchedItems.isNotEmpty()) {
                                            "${platform.matchedItems.size} IPTV-Einträge →"
                                        } else {
                                            "Menü öffnen →"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (platform.matchedItems.isNotEmpty()) PitchEmerald else HerthaSkyAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 2. WIEDERGABE FORTSETZEN (zuletzt geschaute Filme & Serien mit letztem Stand)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Wiedergabe fortsetzen",
                    subtitle = "Zuletzt geschaute Filme & Serien mit letztem Stand, Staffel/Folge & IMDb",
                    actionLabel = "Mediathek",
                    onActionClick = onOpenMediaLibrary
                )
                if (recentlyWatchedMedia.isEmpty()) {
                    TvFocusCard(
                        onClick = onOpenMediaLibrary,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "continue_empty_card"
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = HerthaSkyAccent)
                            Column {
                                Text("Noch keine angefangenen Filme oder Serien", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                                Text("Starte einen Titel aus der Mediathek – dein letzter Stand wird automatisch gespeichert.", style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(recentlyWatchedMedia, key = { "resume_${it.id}" }) { media ->
                            RichMediaCard(
                                item = media,
                                showProgress = true,
                                modifier = Modifier,
                                onClick = { onPlayChannel(media) }
                            )
                        }
                    }
                }
            }
        }

        // Weil du sahst: mehr aus deinen zuletzt gesehenen Kategorien
        item {
            val seenGroups = remember(recentlyWatchedMedia) {
                recentlyWatchedMedia
                    .map { StreamingWorlds.normalizeCategory(it.groupTitle) }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(2)
                    .map { it.key }
            }
            val recommendations = remember(newestMovies, newestSeries, seenGroups, recentlyWatchedMedia) {
                val seenIds = recentlyWatchedMedia.mapTo(mutableSetOf()) { it.id }
                (newestMovies + newestSeries).filter {
                    StreamingWorlds.normalizeCategory(it.groupTitle) in seenGroups && it.id !in seenIds
                }
            }
            if (recommendations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitleRow(
                        title = "Weil du sahst",
                        subtitle = "Mehr aus deinen zuletzt gesehenen Kategorien"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(recommendations, key = { "because_${it.id}" }) { item ->
                            RichMediaCard(
                                item = item,
                                showProgress = item.resumePositionMs > 0L,
                                onClick = { onPlayChannel(item) }
                            )
                        }
                    }
                }
            }
        }

        // 3. LIVE IM TV: NUR FAVORITEN + Möglichkeit direkt Favoriten hinzuzufügen
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlexibleSplitBar(
                    minSplitWidth = 600.dp,
                    startContent = {
                        Column {
                            Text(
                                text = "Live im TV · Meine Favoriten (${favoriteLiveChannels.size})",
                                style = MaterialTheme.typography.headlineSmall,
                                color = HerthaWhite
                            )
                            Text(
                                text = "Auf deine Favoritensender beschränkt – mit EPG & Schnellauswahl",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HerthaTextMuted
                            )
                        }
                    },
                    endContent = {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvActionButton(
                                label = "Favoriten hinzufügen",
                                icon = Icons.Default.Add,
                                selected = true,
                                onClick = { showFavoritePickerDialog = true },
                                testTag = "home_add_favorites_btn"
                            )
                            TvActionButton(
                                label = "Alle Sender & EPG",
                                icon = Icons.Default.LiveTv,
                                onClick = onOpenLiveTv,
                                testTag = "home_open_livetv_btn"
                            )
                        }
                    }
                )

                if (favoriteLiveChannels.isEmpty()) {
                    TvFocusCard(
                        onClick = { showFavoritePickerDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "home_no_favorites_card"
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = AmberGold)
                            Column {
                                Text("Noch keine Live-TV Favoriten ausgewählt", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                                Text("Klicke hier, um Sender aus deinem deutschen oder polnischen TV als Favorit zu markieren.", style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(favoriteLiveChannels, key = { "fav_live_${it.id}" }) { channel ->
                            val epg = upcomingEpg.firstOrNull {
                                it.epgChannelId.equals(channel.epgChannelId, ignoreCase = true) &&
                                    it.startTimeMillis <= currentTimeMillis && it.endTimeMillis >= currentTimeMillis
                            }
                            ChannelPreviewCard(
                                channel = channel,
                                epg = epg,
                                nowMillis = currentTimeMillis,
                                onClick = { onPlayChannel(channel) }
                            )
                        }
                        item {
                            TvFocusCard(
                                onClick = { showFavoritePickerDialog = true },
                                modifier = Modifier
                                    .width(175.dp)
                                    .height(166.dp),
                                containerColor = HerthaSurfaceElevated,
                                testTag = "home_add_fav_tile"
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Favorit hinzufügen", tint = AmberGold, modifier = Modifier.size(34.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Favorit\nhinzufügen", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. YOUTUBE KOMMT HÖHER: Generelle Suche + Letzte Suchen + Empfehlungen (ohne Hertha-Menü)
        // (hidden in the simplified kids edition)
        if (!BuildConfig.IS_KIDS) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "YouTube · Suche & Empfehlungen",
                    subtitle = "Generelle Suche mit Verlauf aus deinen letzten Suchen & personalisierten Empfehlungen"
                )

                FlexibleSplitBar(
                    minSplitWidth = 580.dp,
                    startContent = {
                        OutlinedTextField(
                            value = youTubeQuery,
                            onValueChange = onYouTubeQueryChange,
                            placeholder = { Text("YouTube durchsuchen (Filme, Musik, Sport, Technik…)") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = HerthaSkyAccent)
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { onYouTubeSearch(youTubeQuery, youTubeCategory) }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    endContent = {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvActionButton(
                                label = "Suchen",
                                icon = Icons.Default.Search,
                                selected = true,
                                accentColor = YouTubeRed,
                                onClick = { onYouTubeSearch(youTubeQuery, youTubeCategory) },
                                testTag = "home_youtube_search_btn"
                            )
                            TvActionButton(
                                label = "Empfehlungen",
                                icon = Icons.Default.Refresh,
                                onClick = {
                                    onYouTubeQueryChange("")
                                    onYouTubeSearch("", "Empfohlen")
                                },
                                testTag = "home_youtube_refresh_btn"
                            )
                        }
                    }
                )

                if (isLoadingYouTube) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = HerthaElectricBlue, strokeWidth = 2.5.dp)
                        Text("Lade YouTube-Videos…", style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(youTubeVideos, key = { it.videoId }) { video ->
                            TvFocusCard(
                                onClick = { onPlayYouTubeVideo(video) },
                                modifier = Modifier.width(250.dp),
                                testTag = "yt_card_${video.videoId}"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(136.dp)
                                        .background(HerthaAbyss)
                                ) {
                                    AsyncImage(
                                        model = video.thumbnailUrl,
                                        contentDescription = video.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        color = HerthaAbyss.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = video.durationOrDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HerthaWhite,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        color = YouTubeRed.copy(alpha = 0.9f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = HerthaWhite,
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = video.channelName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HerthaTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // Sprachfilter für die folgenden Neuerscheinungen-Sections
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Sprache:", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                TvFilterChip(label = "🌍 Alle", selected = homeLanguage == "Alle", onClick = { homeLanguage = "Alle" })
                TvFilterChip(label = "🇩🇪 Deutsch", selected = homeLanguage == "Deutsch", onClick = { homeLanguage = "Deutsch" })
                TvFilterChip(label = "🇵🇱 Polnisch", selected = homeLanguage == "Polnisch", onClick = { homeLanguage = "Polnisch" })
            }
        }

        // 5. NEUESTE FILME (getrennt von Serien)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Neueste Filme",
                    subtitle = "Aktuelle Kinofilme & VODs vom IPTV-Anbieter mit IMDb-Daten",
                    actionLabel = "Alle Filme",
                    onActionClick = onOpenMovies
                )
                if (homeMovies.isEmpty()) {
                    TvFocusCard(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Noch keine Filme geladen", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                            Text("Importiere Filme über Xtream Codes oder M3U in den Einstellungen.", style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(homeMovies, key = { "new_movie_${it.id}" }) { movie ->
                            RichMediaCard(
                                item = movie,
                                showProgress = movie.resumePositionMs > 0L,
                                onClick = { onPlayChannel(movie) }
                            )
                        }
                    }
                }
            }
        }

        // 6. NEUESTE SERIEN (getrennt von Filmen)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Neueste Serien",
                    subtitle = "Aktuelle Serien & Episoden vom IPTV-Anbieter mit Staffel/Folge & IMDb",
                    actionLabel = "Alle Serien",
                    onActionClick = onOpenSeries
                )
                if (homeSeries.isEmpty()) {
                    TvFocusCard(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Noch keine Serien geladen", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                            Text("Importiere Serien über Xtream Codes oder M3U in den Einstellungen.", style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(homeSeries, key = { "new_series_${it.id}" }) { ep ->
                            RichMediaCard(
                                item = ep,
                                showProgress = ep.resumePositionMs > 0L,
                                onClick = { onPlayChannel(ep) }
                            )
                        }
                    }
                }
            }
        }

        // 7. HERTHA BSC · NÄCHSTES SPIEL & TV-KANAL
        // (hidden in the simplified kids edition)
        if (!BuildConfig.IS_KIDS) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Hertha BSC · Nächstes Spiel & TV-Kanal",
                    subtitle = "Live-Spielplan aus dem Netz direkt mit deinen IPTV-Sportsendern verknüpft",
                    actionLabel = "Matchcenter öffnen",
                    onActionClick = onOpenHerthaMatchcenter
                )
                Surface(
                    color = HerthaSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(HerthaRoyalBlue.copy(alpha = 0.45f), HerthaSurface)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (featuredHerthaMatch != null) {
                            val score = if (featuredHerthaMatch.homeGoals != null && featuredHerthaMatch.awayGoals != null) {
                                "${featuredHerthaMatch.homeGoals} : ${featuredHerthaMatch.awayGoals}"
                            } else {
                                "VS"
                            }
                            FlexibleSplitBar(
                                minSplitWidth = 520.dp,
                                startContent = {
                                    Column {
                                        Text(
                                            text = "${featuredHerthaMatch.competition} · ${featuredHerthaMatch.matchdayName} · ${featuredHerthaMatch.dateTimeIso.take(10)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = HerthaSkyAccent
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${featuredHerthaMatch.homeTeam}  $score  ${featuredHerthaMatch.awayTeam}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = HerthaWhite
                                        )
                                        Text(
                                            text = "Stadion: ${featuredHerthaMatch.venue} · Übertragung: ${featuredHerthaMatch.suggestedBroadcastHint}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HerthaTextMuted
                                        )
                                    }
                                },
                                endContent = {
                                    TvActionButton(
                                        label = "Matchcenter",
                                        icon = Icons.Default.SportsSoccer,
                                        selected = true,
                                        onClick = onOpenHerthaMatchcenter
                                    )
                                }
                            )
                        } else {
                            Text(
                                text = "Lade Hertha-BSC-Spielplan von OpenLigaDB…",
                                style = MaterialTheme.typography.titleMedium,
                                color = HerthaWhite
                            )
                        }

                        if (matchingHerthaChannels.isNotEmpty()) {
                            Text(
                                text = "Direkt im IPTV ansehen:",
                                style = MaterialTheme.typography.labelLarge,
                                color = PitchEmerald
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(matchingHerthaChannels.take(8), key = { "hertha_link_${it.id}" }) { ch ->
                                    TvActionButton(
                                        label = ch.name,
                                        icon = Icons.Default.PlayArrow,
                                        selected = true,
                                        onClick = { onPlayChannel(ch) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (selectedPlatform != null) {
        StreamingServiceMenuDialog(
            platform = selectedPlatform,
            allIptvItems = allIptvItems,
            onPlayItem = { item ->
                activeStreamingMenuPlatformId = null
                onPlayChannel(item)
            },
            onToggleFavorite = onToggleFavorite,
            onOpenSettings = {
                activeStreamingMenuPlatformId = null
                onOpenSettings()
            },
            onDismiss = { activeStreamingMenuPlatformId = null }
        )
    }

    if (showFavoritePickerDialog) {
        FavoriteChannelsPickerDialog(
            liveChannels = liveChannels,
            onToggleFavorite = onToggleFavorite,
            onPlayChannel = { ch ->
                showFavoritePickerDialog = false
                onPlayChannel(ch)
            },
            onDismiss = { showFavoritePickerDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamingServiceMenuDialog(
    platform: LinkedStreamingPlatform,
    allIptvItems: List<ChannelEntity>,
    onPlayItem: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        var selectedFilter by remember(platform.spec.id, platform.matchedItems.any { it.isFavorite }) {
            mutableStateOf(if (platform.matchedItems.any { it.isFavorite }) "Favoriten" else "Alle")
        }

        val sourceItems = platform.matchedItems
        val groupFilters = remember(sourceItems, platform.spec.displayName) {
            buildList {
                add("Favoriten" to "Favoriten")
                add("Alle" to "Alle")
                if (sourceItems.any { it.contentType == ContentType.LIVE }) add("Live-TV" to "Live-TV")
                if (sourceItems.any { it.contentType == ContentType.MOVIE }) add("Filme" to "Filme")
                if (sourceItems.any { it.contentType == ContentType.SERIES }) add("Serien" to "Serien")
                val prefix = Regex("^" + Regex.escape(platform.spec.displayName) + "\\s*[-:|/]\\s*", RegexOption.IGNORE_CASE)
                sourceItems.map { it.groupTitle.trim() }
                    .filter { it.isNotBlank() }
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .forEach { group ->
                        val label = group.replace(prefix, "").trim()
                        if (label.isNotBlank() && !label.equals(platform.spec.displayName, ignoreCase = true)) {
                            add(group to label)
                        }
                    }
            }.distinctBy { it.first.lowercase(Locale.ROOT) }
        }

        val visibleItems = remember(sourceItems, selectedFilter) {
            val filtered = when (selectedFilter) {
                "Favoriten" -> sourceItems.filter { it.isFavorite }
                "Alle" -> sourceItems
                "Live-TV" -> sourceItems.filter { it.contentType == ContentType.LIVE }
                "Filme" -> sourceItems.filter { it.contentType == ContentType.MOVIE }
                "Serien" -> sourceItems.filter { it.contentType == ContentType.SERIES }
                else -> sourceItems.filter { it.groupTitle.equals(selectedFilter, ignoreCase = true) }
            }
            filtered.sortedWith(compareByDescending<ChannelEntity> { it.isFavorite }.thenBy { it.name.lowercase(Locale.ROOT) })
        }

        Surface(
            color = HerthaNavy,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FlexibleSplitBar(
                    minSplitWidth = 560.dp,
                    startContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(platform.spec.logoResId),
                                contentDescription = platform.spec.displayName,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column {
                                Text(
                                    text = "${platform.spec.displayName} · IPTV-Menü",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = HerthaWhite
                                )
                                Text(
                                    text = "${platform.matchedItems.size} direkte Treffer · ${allIptvItems.size} IPTV-Einträge gesamt",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HerthaSkyAccent
                                )
                            }
                        }
                    },
                    endContent = {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvActionButton(label = "Schließen", compact = true, onClick = onDismiss)
                        }
                    }
                )

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.width(190.dp).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(groupFilters, key = { it.first }) { (filter, label) ->
                            TvFilterChip(
                                label = label,
                                selected = selectedFilter.equals(filter, ignoreCase = true),
                                onClick = { selectedFilter = filter },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (visibleItems.isEmpty()) {
                        Surface(
                            color = HerthaSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (selectedFilter == "Favoriten") {
                                        "Keine Favoriten für ${platform.spec.displayName}."
                                    } else {
                                        "Keine IPTV-Einträge für ${platform.spec.displayName} gefunden."
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HerthaWhite
                                )
                                Text(
                                    text = "Importiere eine Xtream-Codes- oder M3U-Playlist in den Einstellungen.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HerthaTextMuted
                                )
                                TvActionButton(
                                    label = "IPTV-Daten eingeben",
                                    selected = true,
                                    onClick = onOpenSettings
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleItems.take(60), key = { "menu_${it.id}" }) { item ->
                                TvFocusCard(
                                    onClick = { onPlayItem(item) },
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = HerthaSurface
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(HerthaAbyss),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.logoUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = item.logoUrl,
                                                    contentDescription = item.name,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(4.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = when (item.contentType) {
                                                        ContentType.LIVE -> Icons.Default.LiveTv
                                                        ContentType.MOVIE -> Icons.Default.Movie
                                                        ContentType.SERIES -> Icons.Default.Tv
                                                    },
                                                    contentDescription = item.name,
                                                    tint = HerthaSkyAccent
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = HerthaWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val kind = when (item.contentType) {
                                                ContentType.LIVE -> "Live-TV"
                                                ContentType.MOVIE -> "Film"
                                                ContentType.SERIES -> "Serie S ${item.seasonNumber}E ${item.episodeNumber}"
                                            }
                                            Text(
                                                text = "${kind} · ${item.groupTitle}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = HerthaTextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            TvActionButton(
                                                label = if (item.isFavorite) "★" else "☆",
                                                selected = item.isFavorite,
                                                compact = true,
                                                onClick = { onToggleFavorite(item) }
                                            )
                                            TvActionButton(
                                                label = "Abspielen",
                                                icon = Icons.Default.PlayArrow,
                                                selected = true,
                                                compact = true,
                                                onClick = { onPlayItem(item) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FavoriteChannelsPickerDialog(
    liveChannels: List<ChannelEntity>,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onPlayChannel: (ChannelEntity) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        var search by remember { mutableStateOf("") }
        var langFilter by remember { mutableStateOf("Alle") }

        val sortedChannels = remember(liveChannels, search, langFilter) {
            StreamingWorlds.sortLiveChannelsForTvMenu(liveChannels).filter { ch ->
                val matchesSearch = search.isBlank() ||
                    ch.name.contains(search, ignoreCase = true) ||
                    ch.groupTitle.contains(search, ignoreCase = true)
                val lang = StreamingWorlds.detectLanguage(ch)
                val matchesLang = when (langFilter) {
                    "Deutsch" -> lang == ChannelLanguage.GERMAN
                    "Polnisch" -> lang == ChannelLanguage.POLISH
                    else -> true
                }
                matchesSearch && matchesLang
            }
        }

        Surface(
            color = HerthaNavy,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 600.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlexibleSplitBar(
                    minSplitWidth = 500.dp,
                    startContent = {
                        Column {
                            Text(
                                text = "Live-TV Favoriten verwalten",
                                style = MaterialTheme.typography.headlineSmall,
                                color = HerthaWhite
                            )
                            Text(
                                text = "Wähle Sender für deinen Live-TV Bereich auf dem Home-Bildschirm",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HerthaSkyAccent
                            )
                        }
                    },
                    endContent = {
                        TvActionButton(label = "Fertig", selected = true, onClick = onDismiss)
                    }
                )

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Sender suchen…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Alle", "Deutsch", "Polnisch").forEach { tab ->
                        TvFilterChip(
                            label = tab,
                            selected = langFilter == tab,
                            onClick = { langFilter = tab }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortedChannels, key = { "pick_fav_${it.id}" }) { ch ->
                        val langTag = StreamingWorlds.detectLanguage(ch).shortTag
                        TvFocusCard(
                            onClick = { onToggleFavorite(ch) },
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = if (ch.isFavorite) HerthaRoyalBlue.copy(alpha = 0.35f) else HerthaSurface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (ch.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Favorit",
                                    tint = if (ch.isFavorite) AmberGold else HerthaTextMuted
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "[$langTag] ${ch.groupTitle}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HerthaTextMuted,
                                        maxLines = 1
                                    )
                                }
                                TvActionButton(
                                    label = "Play",
                                    icon = Icons.Default.PlayArrow,
                                    compact = true,
                                    onClick = { onPlayChannel(ch) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelPreviewCard(
    channel: ChannelEntity,
    epg: EpgProgramEntity?,
    nowMillis: Long,
    onClick: () -> Unit
) {
    TvFocusCard(
        onClick = onClick,
        modifier = Modifier.width(240.dp),
        testTag = "channel_card_${channel.id}"
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(HerthaRoyalBlue.copy(alpha = 0.45f), HerthaAbyss)
                        )
                    )
                    .padding(12.dp)
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(58.dp)
                            .align(Alignment.Center)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.LiveTv,
                        contentDescription = channel.name,
                        tint = HerthaSkyAccent,
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.Center)
                    )
                }

                Surface(
                    color = AmberGold,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = "FAVORIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = HerthaAbyss,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = HerthaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = epg?.title ?: channel.groupTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HerthaTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (epg != null && epg.endTimeMillis > epg.startTimeMillis) {
                    val progress = ((nowMillis - epg.startTimeMillis).toFloat() /
                        (epg.endTimeMillis - epg.startTimeMillis).toFloat()).coerceIn(0f, 1f)
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = HerthaElectricBlue,
                        trackColor = HerthaAbyss
                    )
                }
            }
        }
    }
}

@Composable
private fun RichMediaCard(
    item: ChannelEntity,
    showProgress: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TvFocusCard(
        onClick = onClick,
        modifier = modifier.width(210.dp),
        testTag = "media_card_${item.id}"
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .background(HerthaNavy),
                contentAlignment = Alignment.Center
            ) {
                if (item.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.logoUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = item.name,
                        tint = HerthaSkyAccent,
                        modifier = Modifier.size(44.dp)
                    )
                }

                val imdbBadge = item.imdbRating.ifBlank { item.rating }
                if (imdbBadge.isNotBlank()) {
                    Surface(
                        color = AmberGold,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "IMDb $imdbBadge",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaAbyss,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (item.contentType == ContentType.SERIES && item.seasonNumber > 0) {
                    Surface(
                        color = HerthaRoyalBlue.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "S${item.seasonNumber.toString().padStart(2, '0')}E${item.episodeNumber.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (item.contentType == ContentType.SERIES && item.seriesName.isNotBlank()) {
                        "${item.seriesName} · S${item.seasonNumber}E${item.episodeNumber}"
                    } else {
                        item.name
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = HerthaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val metaLine = listOfNotNull(
                    item.releaseYear.takeIf { it.isNotBlank() },
                    item.imdbId.takeIf { it.isNotBlank() },
                    item.groupTitle.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                Text(
                    text = metaLine.ifBlank { "IPTV Mediathek" },
                    style = MaterialTheme.typography.labelSmall,
                    color = HerthaSkyAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (showProgress && item.durationMs > 0L && item.resumePositionMs > 0L) {
                    val ratio = (item.resumePositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                    val minsWatched = item.resumePositionMs / 60_000L
                    val minsTotal = item.durationMs / 60_000L
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = PitchEmerald,
                        trackColor = HerthaAbyss
                    )
                    Text(
                        text = "Stand: ${(ratio * 100).toInt()}% ($minsWatched/$minsTotal Min.)",
                        style = MaterialTheme.typography.labelSmall,
                        color = PitchEmerald
                    )
                }
            }
        }
    }
}
