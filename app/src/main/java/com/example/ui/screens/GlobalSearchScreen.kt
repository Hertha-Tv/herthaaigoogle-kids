package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.components.TvKeyboardDialog
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite

/**
 * Global search across live TV, movies and series with the D-pad keyboard.
 * Starts from the active profile's default language.
 */
@Composable
fun GlobalSearchScreen(
    liveChannels: List<ChannelEntity>,
    movies: List<ChannelEntity>,
    seriesEpisodes: List<ChannelEntity>,
    favorites: List<ChannelEntity>,
    defaultLanguage: String = "Alle",
    onPlayItem: (ChannelEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showKeyboard by remember { mutableStateOf(false) }
    var languageFilter by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    val searchFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { runCatching { searchFocus.requestFocus() } }

    fun matchesLang(item: ChannelEntity): Boolean = when (languageFilter) {
        "Deutsch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.GERMAN
        "Polnisch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.POLISH
        else -> true
    }

    fun matchesQuery(item: ChannelEntity): Boolean = query.isBlank() ||
        item.name.contains(query, ignoreCase = true) ||
        item.groupTitle.contains(query, ignoreCase = true) ||
        item.seriesName.contains(query, ignoreCase = true)

    val liveResults = remember(liveChannels, query, languageFilter) {
        liveChannels.filter { matchesLang(it) && matchesQuery(it) }
    }
    val movieResults = remember(movies, query, languageFilter) {
        movies.filter { matchesLang(it) && matchesQuery(it) }
    }
    val seriesResults = remember(seriesEpisodes, query, languageFilter) {
        seriesEpisodes
            .filter { matchesLang(it) && matchesQuery(it) }
            .groupBy { it.seriesName.ifBlank { it.name } }
            .values
            .mapNotNull { episodes -> episodes.firstOrNull() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitleRow(
            title = "Suche",
            subtitle = "Sender, Filme und Serien aus deiner IPTV-Playlist durchsuchen"
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvActionButton(
                label = query.ifBlank { "Suchbegriff eingeben…" },
                icon = Icons.Default.Search,
                selected = query.isNotBlank(),
                onClick = { showKeyboard = true },
                modifier = Modifier.weight(1f).focusRequester(searchFocus)
            )
            TvFilterChip(label = "🌍 Alle", selected = languageFilter == "Alle", onClick = { languageFilter = "Alle" })
            TvFilterChip(label = "🇩🇪 Deutsch", selected = languageFilter == "Deutsch", onClick = { languageFilter = "Deutsch" })
            TvFilterChip(label = "🇵🇱 Polnisch", selected = languageFilter == "Polnisch", onClick = { languageFilter = "Polnisch" })
        }

        if (showKeyboard) {
            TvKeyboardDialog(
                initialValue = query,
                label = "Suche",
                onDone = { query = it; showKeyboard = false },
                onCancel = { showKeyboard = false }
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (query.isBlank()) {
                if (favorites.isNotEmpty()) {
                    item {
                        Text(
                            text = "Deine Favoriten",
                            style = MaterialTheme.typography.titleMedium,
                            color = HerthaWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(favorites.take(16), key = { "fav_${it.id}" }) { fav ->
                                VodPosterCard(item = fav, onClick = { onPlayItem(fav) })
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = "Tipp: Über die Fernbedienungs-Tastatur nach Sendern, Filmen oder Serien suchen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HerthaTextMuted
                    )
                }
            } else {
                if (liveResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Sender (${liveResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = HerthaWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(liveResults.take(24), key = { "live_${it.id}" }) { channel ->
                                TvFocusCard(
                                    onClick = { onPlayItem(channel) },
                                    modifier = Modifier.width(190.dp),
                                    testTag = "search_live_${channel.id}"
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(100.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(HerthaNavy),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (channel.logoUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = channel.logoUrl,
                                                    contentDescription = channel.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = HerthaSkyAccent, modifier = Modifier.size(40.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = channel.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = HerthaWhite,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = StreamingWorlds.normalizeCategory(channel.groupTitle),
                                            style = MaterialTheme.typography.labelSmall,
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

                if (movieResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Filme (${movieResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = HerthaWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(movieResults.take(24), key = { "movie_${it.id}" }) { movie ->
                                VodPosterCard(item = movie, onClick = { onPlayItem(movie) })
                            }
                        }
                    }
                }

                if (seriesResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Serien (${seriesResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = HerthaWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(seriesResults.take(24), key = { "series_${it.id}" }) { firstEp ->
                                VodPosterCard(item = firstEp, onClick = { onPlayItem(firstEp) })
                            }
                        }
                    }
                }

                if (liveResults.isEmpty() && movieResults.isEmpty() && seriesResults.isEmpty()) {
                    item {
                        Text(
                            text = "Keine Treffer für \u201E$query\u201C. Prüfe die Schreibweise oder ändere die Sprache.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = HerthaTextMuted
                        )
                    }
                }
            }
        }
    }
}
