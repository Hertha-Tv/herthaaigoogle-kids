package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.network.ChannelLanguage
import com.example.data.network.OfflineDownload
import com.example.data.network.StreamingWorlds
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.components.TvKeyboardDialog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaLibraryScreen(
    movies: List<ChannelEntity>,
    seriesEpisodes: List<ChannelEntity>,
    favorites: List<ChannelEntity>,
    onPlayItem: (ChannelEntity) -> Unit,
    onOpenSettings: () -> Unit,
    mediaMode: String = "ALL", // "MOVIES", "SERIES", "ALL"
    defaultLanguage: String = "Alle",
    onPlayTrailer: (ChannelEntity) -> Unit = {},
    seriesRecordTitles: List<String> = emptyList(),
    onToggleSeriesRecording: (String) -> Unit = {},
    hiddenCategories: List<String> = emptyList(),
    categoryRenames: Map<String, String> = emptyMap(),
    offlineDownloads: List<OfflineDownload> = emptyList(),
    downloadProgress: Map<Long, Float> = emptyMap(),
    onDownloadOffline: (ChannelEntity) -> Unit = {},
    onDeleteOffline: (Long) -> Unit = {}
) {
    var activeTab by remember(mediaMode) {
        mutableStateOf(
            when (mediaMode) {
                "SERIES" -> "Serien"
                else -> "Filme"
            }
        )
    }

    // Selectable language filter: Alle (default) / Deutsch (strict) / Polnisch.
    var languageFilter by remember(mediaMode, defaultLanguage) { mutableStateOf(defaultLanguage) }
    var showOnlyFavorites by remember(mediaMode) { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedIptvCategory by remember { mutableStateOf("Alle") }
    var selectedSeriesName by remember { mutableStateOf<String?>(null) }
    var onlyWithPoster by remember { mutableStateOf(false) }
    var onlyWithImdb by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("Neueste") }
    var windowCount by remember { mutableIntStateOf(300) }
    var showKeyboard by remember { mutableStateOf(false) }
    var detailItem by remember { mutableStateOf<ChannelEntity?>(null) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(searchQuery, languageFilter, activeTab, selectedIptvCategory, onlyWithPoster, onlyWithImdb, sortMode, showOnlyFavorites) {
        windowCount = 300
    }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val favoriteIds = remember(favorites) { favorites.mapTo(mutableSetOf()) { it.id } }
    val iptvCategories = remember(movies, seriesEpisodes, hiddenCategories, categoryRenames) {
        listOf("Alle") + StreamingWorlds.sortedCategories((movies + seriesEpisodes).map { it.groupTitle })
            .filter { it !in hiddenCategories }
            .map { categoryRenames[it] ?: it }
    }

    val matchesLanguage: (ChannelEntity) -> Boolean = remember(languageFilter) {
        { item ->
            val lang = StreamingWorlds.detectLanguage(item)
            when (languageFilter) {
                "Polnisch" -> lang == ChannelLanguage.POLISH
                "Deutsch" -> lang == ChannelLanguage.GERMAN
                else -> true // Alle Sprachen
            }
        }
    }

    val germanMovieCount = remember(movies) {
        movies.count { StreamingWorlds.detectLanguage(it) == ChannelLanguage.GERMAN }
    }
    val polishMovieCount = remember(movies) {
        movies.count { StreamingWorlds.detectLanguage(it) == ChannelLanguage.POLISH }
    }

    val germanSeriesCount = remember(seriesEpisodes) {
        seriesEpisodes.count { StreamingWorlds.detectLanguage(it) == ChannelLanguage.GERMAN }
    }
    val polishSeriesCount = remember(seriesEpisodes) {
        seriesEpisodes.count { StreamingWorlds.detectLanguage(it) == ChannelLanguage.POLISH }
    }

    val seriesGroups = remember(seriesEpisodes, searchQuery, languageFilter, favoriteIds, selectedIptvCategory, onlyWithPoster, onlyWithImdb, sortMode) {
        val grouped = seriesEpisodes
            .filter {
                matchesLanguage(it) &&
                    (!onlyWithPoster || it.logoUrl.isNotBlank()) &&
                    (!onlyWithImdb || it.imdbRating.isNotBlank() || it.rating.isNotBlank()) &&
                    (searchQuery.isBlank() ||
                        it.seriesName.contains(searchQuery, true) ||
                        it.name.contains(searchQuery, true) ||
                        it.groupTitle.contains(searchQuery, true)) &&
                    (selectedIptvCategory == "Alle" || (categoryRenames[StreamingWorlds.normalizeCategory(it.groupTitle)] ?: StreamingWorlds.normalizeCategory(it.groupTitle)) == selectedIptvCategory)
            }
            .groupBy { it.seriesName.ifBlank { it.name } }
            .toList()
        val sorted = when (sortMode) {
            "Beste Bewertung" -> grouped.sortedWith(
                compareByDescending<Pair<String, List<ChannelEntity>>> { (_, episodes) -> episodes.any { it.isFavorite || it.id in favoriteIds } }
                    .thenByDescending { (_, episodes) -> episodes.maxOfOrNull { ep -> (ep.imdbRating.ifBlank { ep.rating }).toFloatOrNull() ?: -1f } ?: -1f }
            )
            "A–Z" -> grouped.sortedBy { (name, _) -> name.lowercase() }
            else -> grouped.sortedByDescending { (_, episodes) -> episodes.any { it.isFavorite || it.id in favoriteIds } }
        }
        sorted.toMap()
    }

    val filteredMovies = remember(movies, searchQuery, languageFilter, favoriteIds, selectedIptvCategory, onlyWithPoster, onlyWithImdb, sortMode) {
        val filtered = movies.filter {
            matchesLanguage(it) &&
                (!onlyWithPoster || it.logoUrl.isNotBlank()) &&
                (!onlyWithImdb || it.imdbRating.isNotBlank() || it.rating.isNotBlank()) &&
                (searchQuery.isBlank() ||
                    it.name.contains(searchQuery, true) ||
                    it.groupTitle.contains(searchQuery, true)) &&
                (selectedIptvCategory == "Alle" || (categoryRenames[StreamingWorlds.normalizeCategory(it.groupTitle)] ?: StreamingWorlds.normalizeCategory(it.groupTitle)) == selectedIptvCategory)
        }
        when (sortMode) {
            "Beste Bewertung" -> filtered.sortedWith(
                compareByDescending<ChannelEntity> { it.isFavorite || it.id in favoriteIds }
                    .thenByDescending { (it.imdbRating.ifBlank { it.rating }).toFloatOrNull() ?: -1f }
            )
            "A–Z" -> filtered.sortedWith(
                compareByDescending<ChannelEntity> { it.isFavorite || it.id in favoriteIds }
                    .thenBy { it.name.lowercase() }
            )
            else -> filtered.sortedByDescending { it.isFavorite || it.id in favoriteIds }
        }
    }

    val filteredFavorites = remember(favorites, searchQuery, languageFilter, selectedIptvCategory, onlyWithPoster, onlyWithImdb) {
        favorites.filter {
            matchesLanguage(it) &&
                (!onlyWithPoster || it.logoUrl.isNotBlank()) &&
                (!onlyWithImdb || it.imdbRating.isNotBlank() || it.rating.isNotBlank()) &&
                (selectedIptvCategory == "Alle" || (categoryRenames[StreamingWorlds.normalizeCategory(it.groupTitle)] ?: StreamingWorlds.normalizeCategory(it.groupTitle)) == selectedIptvCategory) &&
                (searchQuery.isBlank() || it.name.contains(searchQuery, true))
        }.sortedBy { it.name.lowercase() }
    }

    val visibleMovies = if (showOnlyFavorites) {
        filteredMovies.filter { it.isFavorite || it.id in favoriteIds }
    } else {
        filteredMovies
    }
    val visibleSeriesGroups = if (showOnlyFavorites) {
        seriesGroups.filterValues { episodes -> episodes.any { it.isFavorite || it.id in favoriteIds } }
    } else {
        seriesGroups
    }

    val screenTitle = when (mediaMode) {
        "MOVIES" -> "Filme · Deutsch & Polnisch"
        "SERIES" -> "Serien · Deutsch & Polnisch"
        else -> "Medien · Filme & Serien"
    }

    val screenSubtitle = when (mediaMode) {
        "MOVIES" -> "Kino- & VOD-Highlights · 🇩🇪 Deutsch ($germanMovieCount) / 🇵🇱 Polnisch ($polishMovieCount) / Alle (${movies.size})"
        "SERIES" -> "Serienstaffeln & Episoden · 🇩🇪 Deutsch ($germanSeriesCount) / 🇵🇱 Polnisch ($polishSeriesCount) / Alle (${seriesEpisodes.size})"
        else -> "Filme (${filteredMovies.size}) & Serien (${seriesGroups.size}) getrennt nach Sprache"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitleRow(
            title = screenTitle,
            subtitle = screenSubtitle
        )

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.width(190.dp).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Medien", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                if (mediaMode == "ALL") {
                    TvFilterChip(label = "Favoriten", selected = activeTab == "Favoriten", icon = Icons.Default.Star,
                        onClick = { activeTab = "Favoriten"; selectedSeriesName = null })
                    TvFilterChip(label = "Filme", selected = activeTab == "Filme", icon = Icons.Default.Movie,
                        onClick = { activeTab = "Filme"; selectedSeriesName = null })
                    TvFilterChip(label = "Serien", selected = activeTab == "Serien", icon = Icons.Default.Tv,
                        onClick = { activeTab = "Serien"; selectedSeriesName = null })
                }
                TvFilterChip(label = "★ Favoriten", selected = showOnlyFavorites, icon = Icons.Default.Star,
                    onClick = { showOnlyFavorites = true; selectedSeriesName = null })
                TvFilterChip(label = "Alle", selected = !showOnlyFavorites,
                    onClick = { showOnlyFavorites = false; selectedSeriesName = null })
                Spacer(modifier = Modifier.height(6.dp))
                Text("Kategorien", style = MaterialTheme.typography.titleSmall, color = HerthaSkyAccent)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(iptvCategories, key = { it }) { category ->
                        TvFilterChip(
                            label = category,
                            selected = selectedIptvCategory == category,
                            onClick = { selectedIptvCategory = category; selectedSeriesName = null },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Sprache", style = MaterialTheme.typography.titleSmall, color = HerthaSkyAccent)
                TvFilterChip(label = "🌍 Alle Sprachen", selected = languageFilter == "Alle",
                    onClick = { languageFilter = "Alle" })
                TvFilterChip(label = "🇩🇪 Deutsch", selected = languageFilter == "Deutsch",
                    onClick = { languageFilter = "Deutsch" })
                TvFilterChip(label = "🇵🇱 Polnisch", selected = languageFilter == "Polnisch",
                    onClick = { languageFilter = "Polnisch" })
                Spacer(modifier = Modifier.height(6.dp))
                Text("Anzeige", style = MaterialTheme.typography.titleSmall, color = HerthaSkyAccent)
                TvFilterChip(label = "Nur mit Poster", selected = onlyWithPoster,
                    onClick = { onlyWithPoster = !onlyWithPoster })
                TvFilterChip(label = "Nur mit IMDb", selected = onlyWithImdb,
                    onClick = { onlyWithImdb = !onlyWithImdb })
                TvFilterChip(label = "Sortierung: Neueste", selected = sortMode == "Neueste",
                    onClick = { sortMode = "Neueste" })
                TvFilterChip(label = "Sortierung: Beste Bewertung", selected = sortMode == "Beste Bewertung",
                    onClick = { sortMode = "Beste Bewertung" })
                TvFilterChip(label = "Sortierung: A–Z", selected = sortMode == "A–Z",
                    onClick = { sortMode = "A–Z" })
            }
            Column(modifier = Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TvActionButton(
                    label = searchQuery.ifBlank { if (activeTab == "Serien") "Serie suchen…" else "Film oder Genre suchen…" },
                    icon = Icons.Default.Search,
                    selected = searchQuery.isNotBlank(),
                    onClick = { showKeyboard = true },
                    modifier = Modifier.fillMaxWidth()
                )
                if (showKeyboard) {
                    TvKeyboardDialog(
                        initialValue = searchQuery,
                        label = if (activeTab == "Serien") "Serie suchen" else "Film oder Genre suchen",
                        onDone = { searchQuery = it; showKeyboard = false },
                        onCancel = { showKeyboard = false }
                    )
                }
        when (activeTab) {
            "Filme" -> {
                if (visibleMovies.isEmpty()) {
                    EmptyMediaState(
                        message = when {
                            showOnlyFavorites -> "Keine favorisierten Filme für diese Auswahl gefunden."
                            languageFilter == "Polnisch" -> "Keine polnischen Filme in deiner IPTV-Playlist gefunden (Gruppen mit PL / Polska / Polski)."
                            languageFilter == "Deutsch" -> "Keine als Deutsch erkannten Filme gefunden. Tipp: Unter „Alle Sprachen“ werden auch Titel ohne Sprachmarkierung gezeigt."
                            else -> "Keine Filme gefunden. Importiere eine M3U/Xtream-Playlist in den Einstellungen."
                        },
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(visibleMovies.take(windowCount), key = { it.id }) { movie ->
                            VodPosterCard(item = movie, onClick = { detailItem = movie })
                        }
                        if (visibleMovies.size > windowCount) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                TvActionButton(
                                    label = "Mehr anzeigen (${visibleMovies.size - windowCount} weitere)",
                                    onClick = { windowCount += 300 },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            "Serien" -> {
                val chosenSeries = selectedSeriesName
                if (chosenSeries != null && visibleSeriesGroups.containsKey(chosenSeries)) {
                    val eps = visibleSeriesGroups[chosenSeries].orEmpty()
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvFilterChip(
                            label = "← Zurück zur Serienübersicht ($chosenSeries)",
                            selected = true,
                            onClick = { selectedSeriesName = null }
                        )
                        TvActionButton(
                            label = if (chosenSeries in seriesRecordTitles) "Serien-Aufnahme AN" else "Serie automatisch aufnehmen",
                            compact = true,
                            selected = chosenSeries in seriesRecordTitles,
                            onClick = { onToggleSeriesRecording(chosenSeries) }
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(eps, key = { it.id }) { ep ->
                                TvFocusCard(onClick = { onPlayItem(ep) }, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Staffel ${ep.seasonNumber} · Episode ${ep.episodeNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HerthaSkyAccent
                                            )
                                            Text(
                                                text = ep.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = HerthaWhite
                                            )
                                        }
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Abspielen", tint = HerthaWhite)
                                    }
                                }
                            }
                        }
                    }
                } else if (visibleSeriesGroups.isEmpty()) {
                    EmptyMediaState(
                        message = when {
                            showOnlyFavorites -> "Keine favorisierten Serien für diese Auswahl gefunden."
                            languageFilter == "Polnisch" -> "Keine polnischen Serien in deiner IPTV-Playlist gefunden (Gruppen mit PL / Polska / Polski)."
                            else -> "Keine deutschen Serien gefunden. Importiere eine M3U/Xtream-Playlist in den Einstellungen."
                        },
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibleSeriesGroups.keys.toList().take(windowCount), key = { it }) { title ->
                            val firstEp = visibleSeriesGroups[title]?.firstOrNull()
                            val imdbRating = firstEp?.let { it.imdbRating.ifBlank { it.rating } }.orEmpty()
                            TvFocusCard(
                                onClick = { selectedSeriesName = title },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(HerthaNavy),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!firstEp?.logoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = firstEp?.logoUrl,
                                                contentDescription = title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Default.Tv, contentDescription = title, tint = HerthaSkyAccent, modifier = Modifier.size(40.dp))
                                        }
                                        if (firstEp != null) {
                                            Surface(
                                                color = HerthaAbyss.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                            ) {
                                                Text(
                                                    text = StreamingWorlds.detectLanguage(firstEp).shortTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = HerthaSkyAccent,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${visibleSeriesGroups[title]?.size ?: 0} Episoden",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaSkyAccent
                                    )
                                    if (imdbRating.isNotBlank()) {
                                        Text(
                                            text = "IMDb $imdbRating",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        if (visibleSeriesGroups.size > windowCount) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                TvActionButton(
                                    label = "Mehr anzeigen (${visibleSeriesGroups.size - windowCount} weitere)",
                                    onClick = { windowCount += 300 },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                if (filteredFavorites.isEmpty()) {
                    EmptyMediaState(
                        message = "Markiere Filme oder Serien als Favorit, um sie hier griffbereit zu haben.",
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredFavorites.take(windowCount), key = { it.id }) { fav ->
                            VodPosterCard(item = fav, onClick = { detailItem = fav })
                        }
                        if (filteredFavorites.size > windowCount) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                TvActionButton(
                                    label = "Mehr anzeigen (${filteredFavorites.size - windowCount} weitere)",
                                    onClick = { windowCount += 300 },
                                    modifier = Modifier.fillMaxWidth()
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

    detailItem?.let { detail ->
        MediaDetailOverlay(
            item = detail,
            isFavorite = detail.isFavorite || detail.id in favoriteIds,
            downloadProgress = downloadProgress[detail.id],
            isDownloaded = offlineDownloads.any { it.channelId == detail.id },
            onDownload = { onDownloadOffline(detail) },
            onDeleteOffline = { onDeleteOffline(detail.id) },
            onPlay = { detailItem = null; onPlayItem(detail) },
            onTrailer = { onPlayTrailer(detail) },
            onClose = { detailItem = null }
        )
    }
}

@Composable
internal fun MediaDetailOverlay(
    item: ChannelEntity,
    isFavorite: Boolean,
    downloadProgress: Float? = null,
    isDownloaded: Boolean = false,
    onDownload: () -> Unit = {},
    onDeleteOffline: () -> Unit = {},
    onPlay: () -> Unit,
    onTrailer: () -> Unit,
    onClose: () -> Unit
) {
    val playFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { playFocus.requestFocus() } }
    BackHandler { onClose() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(24.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .width(250.dp)
                    .height(375.dp)
                    .clip(RoundedCornerShape(14.dp))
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
                    Icon(Icons.Default.Movie, contentDescription = item.name, tint = HerthaSkyAccent, modifier = Modifier.size(64.dp))
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = HerthaWhite,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.releaseYear.isNotBlank()) {
                        Text(item.releaseYear, style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                    }
                    val rating = item.imdbRating.ifBlank { item.rating }
                    if (rating.isNotBlank()) {
                        Surface(color = AmberGold.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "IMDb $rating",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(StreamingWorlds.detectLanguage(item).label, style = MaterialTheme.typography.bodyMedium, color = HerthaSkyAccent)
                    Text(StreamingWorlds.normalizeCategory(item.groupTitle), style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                    if (isFavorite) {
                        Text("★ Favorit", style = MaterialTheme.typography.bodyMedium, color = AmberGold, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = item.plot.ifBlank { "Keine Beschreibung verfügbar." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = HerthaWhite,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.resumePositionMs > 0L && item.durationMs > 0L) {
                    val pct = ((item.resumePositionMs * 100L) / item.durationMs).coerceIn(0L, 100L)
                    Text(
                        text = "Zuletzt bei ${item.resumePositionMs / 60000} Min. gestoppt ($pct %)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HerthaSkyAccent
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton(
                        label = "Abspielen",
                        icon = Icons.Default.PlayArrow,
                        selected = true,
                        onClick = onPlay,
                        modifier = Modifier.focusRequester(playFocus)
                    )
                    TvActionButton(
                        label = "Trailer ansehen",
                        icon = Icons.Default.PlayArrow,
                        onClick = onTrailer
                    )
                    if (item.contentType != ContentType.LIVE) {
                        if (isDownloaded) {
                            TvActionButton(
                                label = "Offline löschen",
                                compact = true,
                                onClick = onDeleteOffline
                            )
                        } else if (downloadProgress != null) {
                            Text(
                                text = "Lade herunter… ${(downloadProgress * 100).toInt()} %",
                                color = HerthaSkyAccent,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        } else {
                            TvActionButton(
                                label = "Herunterladen",
                                compact = true,
                                onClick = onDownload
                            )
                        }
                    }
                    TvActionButton(
                        label = "Zurück",
                        onClick = onClose
                    )
                }
            }
        }
    }
}

@Composable
internal fun VodPosterCard(item: ChannelEntity, onClick: () -> Unit) {
    val imdbBadge = item.imdbRating.ifBlank { item.rating }
    TvFocusCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(10.dp))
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
                    Icon(Icons.Default.Movie, contentDescription = item.name, tint = HerthaSkyAccent, modifier = Modifier.size(40.dp))
                }
                Surface(
                    color = HerthaAbyss.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = StreamingWorlds.detectLanguage(item).shortTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = HerthaSkyAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (imdbBadge.isNotBlank()) {
                    Surface(
                        color = AmberGold,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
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
                if (item.resumePositionMs > 10_000L) {
                    Surface(
                        color = HerthaRoyalBlue,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Fortsetzen",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = HerthaWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    item.releaseYear.takeIf { it.isNotBlank() },
                    item.groupTitle.takeIf { it.isNotBlank() }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = HerthaTextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyMediaState(
    message: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TvFocusCard(onClick = onOpenSettings, containerColor = HerthaSurface) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Movie, contentDescription = null, tint = HerthaSkyAccent, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = message, style = MaterialTheme.typography.bodyLarge, color = HerthaTextMuted)
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Einstellungen öffnen →", style = MaterialTheme.typography.labelLarge, color = HerthaWhite)
            }
        }
    }
}
