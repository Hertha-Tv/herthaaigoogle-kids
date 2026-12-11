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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ChannelEntity
import com.example.data.network.HerthaMatch
import com.example.data.network.HerthaMatchcenterData
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HerthaMatchcenterScreen(
    data: HerthaMatchcenterData?,
    isLoading: Boolean,
    matchingChannels: List<ChannelEntity>,
    onRefresh: () -> Unit,
    onPlayChannel: (ChannelEntity) -> Unit
) {
    var selectedTab by remember { mutableStateOf("Spiele") }
    var selectedMatch by remember(data) {
        mutableStateOf(
            data?.matches?.firstOrNull { it.isLive }
                ?: data?.matches?.lastOrNull { !it.isFinished }
                ?: data?.matches?.firstOrNull()
        )
    }
    val tabFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { tabFocus.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitleRow(
            title = "Hertha BSC Matchcenter",
            subtitle = "2. Bundesliga · DFB-Pokal · Live-Daten (OpenLigaDB) & TV-Verknüpfung",
            actionLabel = "Aktualisieren",
            onActionClick = onRefresh
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvFilterChip(
                label = "Spiele & Events",
                selected = selectedTab == "Spiele",
                icon = Icons.Default.SportsSoccer,
                onClick = { selectedTab = "Spiele" },
                modifier = Modifier.focusRequester(tabFocus),
                testTag = "hertha_tab_matches"
            )
            TvFilterChip(
                label = "2. Bundesliga Tabelle",
                selected = selectedTab == "Tabelle",
                icon = Icons.Default.TableChart,
                onClick = { selectedTab = "Tabelle" },
                testTag = "hertha_tab_table"
            )
            TvFilterChip(
                label = "Hertha News",
                selected = selectedTab == "News",
                icon = Icons.Default.Newspaper,
                onClick = { selectedTab = "News" },
                testTag = "hertha_tab_news"
            )
        }

        if (isLoading && data == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = HerthaRoyalBlue)
            }
            return@Column
        }

        if (data?.errorMessage != null && data.matches.isEmpty() && data.standings.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HerthaSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(data.errorMessage, color = HerthaWhite, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    TvActionButton(label = "Erneut laden", icon = Icons.Default.Refresh, onClick = onRefresh)
                }
            }
        }

        when (selectedTab) {
            "Spiele" -> {
                val matches = data?.matches.orEmpty()
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    // Matching IPTV Live TV channels bar
                    if (matchingChannels.isNotEmpty()) {
                        item {
                            Text(
                                text = "Passende IPTV-Sportsender im Live-TV",
                                style = MaterialTheme.typography.titleMedium,
                                color = HerthaSkyAccent
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(matchingChannels, key = { "match_ch_${it.id}" }) { ch ->
                                    TvActionButton(
                                        label = ch.name,
                                        icon = Icons.Default.LiveTv,
                                        selected = true,
                                        onClick = { onPlayChannel(ch) }
                                    )
                                }
                            }
                        }
                    }

                    selectedMatch?.let { detail ->
                        item {
                            MatchDetailCard(match = detail)
                        }
                    }

                    items(matches, key = { "${it.competition}_${it.matchId}" }) { match ->
                        TvFocusCard(
                            onClick = { selectedMatch = match },
                            containerColor = if (selectedMatch?.matchId == match.matchId) {
                                HerthaRoyalBlue.copy(alpha = 0.35f)
                            } else {
                                HerthaSurface
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${match.competition} · ${match.matchdayName} · ${match.dateTimeIso.take(10)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (match.isLive) LiveRed else HerthaSkyAccent
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${match.homeTeam}  vs.  ${match.awayTeam}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val score = if (match.homeGoals != null && match.awayGoals != null) {
                                    "${match.homeGoals} : ${match.awayGoals}"
                                } else {
                                    "Offen"
                                }
                                Surface(
                                    color = if (match.isLive) LiveRed else HerthaNavy,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = score,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "Tabelle" -> {
                val rows = data?.standings.orEmpty()
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("#   Verein", color = HerthaTextMuted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Text("Sp   S/U/N   Diff   Pkt", color = HerthaTextMuted, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    items(rows, key = { it.position }) { row ->
                        TvFocusCard(
                            onClick = {},
                            containerColor = if (row.isHertha) HerthaRoyalBlue.copy(alpha = 0.5f) else HerthaSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${row.position}.",
                                    color = if (row.isHertha) HerthaSkyAccent else HerthaTextMuted,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.width(34.dp)
                                )
                                if (row.teamIconUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = row.teamIconUrl,
                                        contentDescription = row.teamName,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Text(
                                    text = row.teamName,
                                    color = HerthaWhite,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (row.isHertha) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${row.matchesPlayed}   ${row.won}/${row.draw}/${row.lost}   ${if (row.goalDiff >= 0) "+${row.goalDiff}" else row.goalDiff}   ${row.points}",
                                    color = HerthaWhite,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                val news = data?.news.orEmpty()
                if (news.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Keine aktuellen Hertha-News im RSS-Feed gefunden.", color = HerthaTextMuted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(news, key = { it.title }) { item ->
                            TvFocusCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = item.pubDate.take(16),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaSkyAccent
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite
                                    )
                                    if (item.summary.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = item.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HerthaTextMuted,
                                            maxLines = 3,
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
    }
}

@Composable
private fun MatchDetailCard(match: HerthaMatch) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HerthaNavy,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${match.competition} · ${match.matchdayName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = HerthaSkyAccent
                )
                Text(
                    text = match.venue,
                    style = MaterialTheme.typography.labelSmall,
                    color = HerthaTextMuted
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = match.homeTeam,
                    style = MaterialTheme.typography.titleLarge,
                    color = HerthaWhite,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = HerthaRoyalBlue,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    val score = if (match.homeGoals != null && match.awayGoals != null) {
                        "${match.homeGoals} : ${match.awayGoals}"
                    } else {
                        "VS"
                    }
                    Text(
                        text = score,
                        style = MaterialTheme.typography.headlineSmall,
                        color = HerthaWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = match.awayTeam,
                    style = MaterialTheme.typography.titleLarge,
                    color = HerthaWhite,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }
            if (match.events.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Tore & Ereignisse:",
                    style = MaterialTheme.typography.labelLarge,
                    color = PitchEmerald
                )
                Spacer(modifier = Modifier.height(6.dp))
                match.events.forEach { ev ->
                    val flags = buildList {
                        if (ev.isPenalty) add("Elfmeter")
                        if (ev.isOwnGoal) add("Eigentor")
                    }.joinToString(", ")
                    Text(
                        text = "${ev.minute}'  ${ev.scoreText}  ${ev.playerName}${if (flags.isNotBlank()) " ($flags)" else ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HerthaWhite
                    )
                }
            }
        }
    }
}
