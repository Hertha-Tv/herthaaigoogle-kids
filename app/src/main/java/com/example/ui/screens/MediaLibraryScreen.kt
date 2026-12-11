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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.network.ChannelLanguage
import com.example.data.network.StreamingWorlds
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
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
    mediaMode: String = "ALL" // "MOVIES", "SERIES", "ALL"
) {
    var activeTab by remember(mediaMode) {
        mutableStateOf(
            when (mediaMode) {
                "SERIES" -> "Serien"
                else -> "Filme"
            }
        )
    }

    // Streng nur Deutsch und Polnisch unterscheiden – Deutsch ist immer #1 und Standard!
    var languageFilter by remember { mutableStateOf("Deutsch") }
    var showOnlyFavorites by remember(mediaMode) { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedIptvCategory by remember { mutableStateOf("Alle") }
    var selectedSeriesName by remember { mutableStateOf<String?>(null) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val favoriteIds = remember(favorites) { favorites.mapTo(mutableSetOf()) { it.id } }
    val iptvCategories = remember(movies, seriesEpisodes) {
        listOf("Alle") + (movies + seriesEpisodes).map { it.groupTitle.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedBy { it.lowercase() }
    }

    val matchesLanguage: (ChannelEntity) -> Boolean = remember(languageFilter) {
        { item ->
            val lang = StreamingWorlds.detectLanguage(item)
            if (languageFilter == "Polnisch") {
                lang == ChannelLanguage.POLISH
            } else {
                // Deutsch ist Standard (#1): Deutsch oder Fallback
                lang == ChannelLanguage.GERMAN || lang == ChannelLanguage.OTHER
            }
        }
    }

    val germanMovieCount = remember(movies) {
        movies.count {
            val l = StreamingWorlds.detectLanguage(it)
            l == ChannelLanguage.GERMAN || l == ChannelLanguage.OTHER
        }
    }
    val polishMovieCount = remember(movies) {
        movies.count { StreamingWorlds.detectLanguage(it) == ChannelLanguage.POLISH }
    }

    val germanSeriesCount = remember(seriesEpisodes) {
        seriesEpisodes.count {
            val l = StreamingWorlds.detectLanguage(it)
            l == ChannelLanguage.GERMAN || l == ChannelLanguage.OTHER
        }
    }
    val polishSeriesCount = remember(seriesEpisodes) {
        seriesEpisodes.count { StreamingWorlds.detectLanguage(it) == ChannelLanguage.POLISH }
    }

    val seriesGroups = remember(seriesEpisodes, searchQuery, languageFilter, favoriteIds, selectedIptvCategory) {
        seriesEpisodes
            .filter {
                matchesLanguage(it) && (searchQuery.isBlank() ||
                    it.seriesName.contains(searchQuery, true) ||
                    it.name.contains(searchQuery, true) ||
                    it.groupTitle.contains(searchQuery, true)) &&
                    (selectedIptvCategory == "Alle" || it.groupTitle == selectedIptvCategory)
            }
            .groupBy { it.seriesName.ifBlank { it.name } }
            .toList()
            .sortedByDescending { (_, episodes) -> episodes.any { it.isFavorite || it.id in favoriteIds } }
            .toMap()
    }

    val filteredMovies = remember(movies, searchQuery, languageFilter, favoriteIds, selectedIptvCategory) {
        movies.filter {
            matchesLanguage(it) && (searchQuery.isBlank() ||
                it.name.contains(searchQuery, true) ||
                it.groupTitle.contains(searchQuery, true)) &&
                (selectedIptvCategory == "Alle" || it.groupTitle == selectedIptvCategory)
        }.sortedByDescending { it.isFavorite || it.id in favoriteIds }
    }

    val filteredFavorites = remember(favorites, searchQuery, languageFilter, selectedIptvCategory) {
        favorites.filter {
            matchesLanguage(it) && (selectedIptvCategory == "Alle" || it.groupTitle == selectedIptvCategory) &&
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
        "MOVIES" -> "Kino- & VOD-Highlights · 🇩🇪 Deutsch (${filteredMovies.size}) / 🇵🇱 Polnisch ($polishMovieCount)"
        "SERIES" -> "Serienstaffeln & Episoden · 🇩🇪 Deutsch (${seriesGroups.size}) / 🇵🇱 Polnisch ($polishSeriesCount)"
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
                TvFilterChip(label = "🇩🇪 Deutsch", selected = languageFilter == "Deutsch",
                    onClick = { languageFilter = "Deutsch" })
                TvFilterChip(label = "🇵🇱 Polnisch", selected = languageFilter == "Polnisch",
                    onClick = { languageFilter = "Polnisch" })
            }
            Column(modifier = Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (activeTab == "Serien") "Serie suchen…" else "Film oder Genre suchen…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
        when (activeTab) {
            "Filme" -> {
                if (visibleMovies.isEmpty()) {
                    EmptyMediaState(
                        message = when {
                            showOnlyFavorites -> "Keine favorisierten Filme für diese Auswahl gefunden."
                            languageFilter == "Polnisch" -> "Keine polnischen Filme in deiner IPTV-Playlist gefunden (Gruppen mit PL / Polska / Polski)."
                            else -> "Keine deutschen Filme gefunden. Importiere eine M3U/Xtream-Playlist in den Einstellungen."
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
                        items(visibleMovies, key = { it.id }) { movie ->
                            VodPosterCard(item = movie, onClick = { onPlayItem(movie) })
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
                        items(visibleSeriesGroups.keys.toList(), key = { it }) { title ->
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
                        items(filteredFavorites, key = { it.id }) { fav ->
                            VodPosterCard(item = fav, onClick = { onPlayItem(fav) })
                        }
                    }
                }
            }
        }
            }
        }
    }
}

@Composable
private fun VodPosterCard(item: ChannelEntity, onClick: () -> Unit) {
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
