package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.network.ChannelLanguage
import com.example.data.network.StreamingWorlds
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaBorderSubtle
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaFocusGlow
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaSurfaceElevated
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * OwlTV original style EPG Layout:
 * - Left Pane: Scrollable Channel List (Favorites, German TV, Polish TV) with logos, names, current airing show + progress bar & upcoming show.
 * - Right Pane: Dedicated EPG Guide for the currently focused channel, showing live show banner with full description,
 *   quick action buttons (Play fullscreen, Favorite, Record, Multiview), and the chronological day schedule.
 */
/** Timeline guide: one row per channel with its upcoming programmes. */
@Composable
private fun ProgrammeGuideList(
    channels: List<ChannelEntity>,
    upcomingEpg: List<EpgProgramEntity>,
    nowMillis: Long,
    timeFormat: SimpleDateFormat,
    modifier: Modifier = Modifier,
    onPlayChannel: (ChannelEntity) -> Unit,
    onScheduleReminder: (ChannelEntity, EpgProgramEntity) -> Unit,
    onScheduleRecording: (ChannelEntity, EpgProgramEntity) -> Unit
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(channels.take(60), key = { "guide_${it.id}" }) { channel ->
            val programs = remember(upcomingEpg, channel) {
                upcomingEpg.filter { matchesEpg(it, channel) }.sortedBy { it.startTimeMillis }.take(6)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvFocusCard(onClick = { onPlayChannel(channel) }, modifier = Modifier.width(210.dp)) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (channel.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = channel.logoUrl,
                                contentDescription = channel.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(38.dp)
                            )
                        } else {
                            Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = HerthaSkyAccent, modifier = Modifier.size(30.dp))
                        }
                        Column {
                            Text(channel.name, style = MaterialTheme.typography.titleSmall, color = HerthaWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(StreamingWorlds.normalizeCategory(channel.groupTitle), style = MaterialTheme.typography.labelSmall, color = HerthaTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (programs.isEmpty()) {
                        item {
                            Text(
                                text = "Kein EPG verfügbar",
                                color = HerthaTextMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 14.dp)
                            )
                        }
                    }
                    items(programs, key = { "guidepg_${channel.id}_${it.startTimeMillis}" }) { prog ->
                        val isCurrent = nowMillis in prog.startTimeMillis until prog.endTimeMillis
                        val isFuture = prog.startTimeMillis > nowMillis
                        TvFocusCard(onClick = { onPlayChannel(channel) }, modifier = Modifier.width(230.dp)) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${timeFormat.format(Date(prog.startTimeMillis))} – ${timeFormat.format(Date(prog.endTimeMillis))}" + if (isCurrent) " · LÄUFT" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) LiveRed else HerthaSkyAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(prog.title, style = MaterialTheme.typography.titleSmall, color = HerthaWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (isFuture) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TvActionButton(label = "Erinnern", compact = true, onClick = { onScheduleReminder(channel, prog) })
                                        TvActionButton(label = "Aufnehmen", compact = true, onClick = { onScheduleRecording(channel, prog) })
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

/** Muted live preview of the focused channel (debounced, released on dispose). */
@Composable
private fun LivePreviewPane(channel: ChannelEntity) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply { volume = 0f }
    }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }
    var lastLoadedUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(channel.streamUrl) {
        delay(600L)
        if (lastLoadedUrl != channel.streamUrl && channel.streamUrl.isNotBlank()) {
            lastLoadedUrl = channel.streamUrl
            player.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            player.prepare()
            player.playWhenReady = true
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        Surface(
            color = HerthaAbyss.copy(alpha = 0.85f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
        ) {
            Text(
                text = "VORSCHAU · ohne Ton",
                style = MaterialTheme.typography.labelSmall,
                color = HerthaWhite,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveTvScreen(
    channels: List<ChannelEntity>,
    categories: List<String>,
    upcomingEpg: List<EpgProgramEntity>,
    isWideScreen: Boolean,
    onPlayChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onStartRecording: (ChannelEntity) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onScheduleReminder: (ChannelEntity, EpgProgramEntity) -> Unit = { _, _ -> },
    onScheduleRecording: (ChannelEntity, EpgProgramEntity) -> Unit = { _, _ -> }
) {
    var showOnlyFavorites by remember(channels) { mutableStateOf(channels.any { it.isFavorite }) }
    var selectedCategory by remember { mutableStateOf("Alle") }
    var searchQuery by remember { mutableStateOf("") }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val sortedBase = remember(channels) {
        StreamingWorlds.sortLiveChannelsForTvMenu(channels).sortedByDescending { it.isFavorite }
    }
    val totalFavoritesCount = remember(sortedBase) { sortedBase.count { it.isFavorite } }
    val totalAllCount = remember(sortedBase) { sortedBase.size }
    var selectedChannel by remember(sortedBase) { mutableStateOf(sortedBase.firstOrNull()) }
    var guideMode by remember { mutableStateOf(false) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val subCategories = remember(categories) {
        listOf("Alle", "Deutsch", "Polnisch") + categories.filter {
            !it.equals("Favoriten", ignoreCase = true) &&
                !it.equals("Alle", ignoreCase = true) &&
                !it.equals("Alle (Sortiert)", ignoreCase = true)
        }
    }

    val filtered = remember(sortedBase, upcomingEpg, showOnlyFavorites, selectedCategory, searchQuery) {
        sortedBase.filter { ch ->
            val lang = StreamingWorlds.detectLanguage(ch)
            val matchesScope = if (showOnlyFavorites) ch.isFavorite else true
            val matchesCat = when (selectedCategory) {
                "Alle" -> true
                "Deutsch" -> lang == ChannelLanguage.GERMAN
                "Polnisch" -> lang == ChannelLanguage.POLISH
                else -> StreamingWorlds.normalizeCategory(ch.groupTitle).equals(selectedCategory, ignoreCase = true)
            }
            val matchesSearch = searchQuery.isBlank() ||
                ch.name.contains(searchQuery, ignoreCase = true) ||
                ch.groupTitle.contains(searchQuery, ignoreCase = true) ||
                upcomingEpg.any { prog ->
                    matchesEpg(prog, ch) && prog.title.contains(searchQuery, ignoreCase = true)
                }
            matchesScope && matchesCat && matchesSearch
        }
    }

    val deSection = remember(filtered) {
        filtered.filter { StreamingWorlds.detectLanguage(it) == ChannelLanguage.GERMAN }
    }
    val plSection = remember(filtered) {
        filtered.filter { StreamingWorlds.detectLanguage(it) == ChannelLanguage.POLISH }
    }
    val otherSection = remember(filtered) {
        filtered.filter {
            val l = StreamingWorlds.detectLanguage(it)
            l != ChannelLanguage.GERMAN && l != ChannelLanguage.POLISH
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }
    val activeChannel = selectedChannel ?: filtered.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitleRow(
            title = if (showOnlyFavorites) "Live-TV · Meine Favoriten" else "Live-TV · Alle Sender",
            subtitle = if (showOnlyFavorites) {
                "Getrennte Favoriten-Auswahl (${filtered.size} von $totalFavoritesCount Sendern)"
            } else {
                "OwlTV EPG · Alle Sender (${filtered.size} von $totalAllCount) · Deutsch (#1) & Polnisch"
            }
        )

        // Primäre getrennte Auswahl: Alle Sender vs. Favoriten
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvFilterChip(
                label = "★ Favoriten ($totalFavoritesCount)",
                icon = Icons.Default.Star,
                selected = showOnlyFavorites,
                onClick = {
                    showOnlyFavorites = true
                    selectedCategory = "Alle"
                },
                modifier = Modifier.focusRequester(firstFocus),
                testTag = "livetv_tab_favorites_only"
            )
            TvFilterChip(
                label = "📺 Alle Sender ($totalAllCount)",
                selected = !showOnlyFavorites,
                onClick = {
                    showOnlyFavorites = false
                    selectedCategory = "Alle"
                },
                testTag = "livetv_tab_all_channels"
            )
            TvFilterChip(
                label = "🗓 Programmguide",
                selected = guideMode,
                onClick = { guideMode = true },
                testTag = "livetv_guide_on"
            )
            TvFilterChip(
                label = "Senderliste",
                selected = !guideMode,
                onClick = { guideMode = false },
                testTag = "livetv_guide_off"
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(if (showOnlyFavorites) "In Favoriten suchen…" else "Sender, Kategorie oder Sendung suchen…")
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(subCategories) { cat ->
                TvFilterChip(
                    label = when (cat) {
                        "Deutsch" -> "🇩🇪 Deutsch"
                        "Polnisch" -> "🇵🇱 Polnisch"
                        else -> cat
                    },
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                color = HerthaSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Keine Sender für diese Auswahl gefunden", color = HerthaTextMuted)
                }
            }
        } else if (guideMode) {
            ProgrammeGuideList(
                channels = filtered,
                upcomingEpg = upcomingEpg,
                nowMillis = nowMillis,
                timeFormat = timeFormat,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onPlayChannel = onPlayChannel,
                onScheduleReminder = onScheduleReminder,
                onScheduleRecording = onScheduleRecording
            )
        } else if (isWideScreen) {
            // OwlTV 2-Pane Layout (Channel List on Left, EPG Schedule & Live Details on Right)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // LEFT PANE: Channels List with Live EPG summary
                LazyColumn(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (showOnlyFavorites) {
                        item(key = "hdr_fav_mode") {
                            Text(
                                text = "★ Meine Favoriten (${filtered.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(filtered, key = { "ch_fav_${it.id}" }) { ch ->
                            val isFirst = ch.id == filtered.firstOrNull()?.id
                            val channelEpgList = remember(upcomingEpg, ch) {
                                upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                            }
                            val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                            val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }

                            OwlChannelRowCard(
                                channel = ch,
                                currentProg = currentProg,
                                nextProg = nextProg,
                                isSelected = activeChannel?.id == ch.id,
                                nowMillis = nowMillis,
                                timeFormat = timeFormat,
                                modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                onSelect = { selectedChannel = ch },
                                onPlay = { onPlayChannel(ch) }
                            )
                        }
                    } else if (selectedCategory == "Alle") {
                        if (deSection.isNotEmpty()) {
                            item(key = "hdr_de") {
                                Text(
                                    text = "🇩🇪 Deutsches TV (${deSection.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HerthaSkyAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(deSection, key = { "ch_de_${it.id}" }) { ch ->
                                val isFirst = ch.id == filtered.firstOrNull()?.id
                                val channelEpgList = remember(upcomingEpg, ch) {
                                    upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                                }
                                val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                                val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }

                                OwlChannelRowCard(
                                    channel = ch,
                                    currentProg = currentProg,
                                    nextProg = nextProg,
                                    isSelected = activeChannel?.id == ch.id,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                    onSelect = { selectedChannel = ch },
                                    onPlay = { onPlayChannel(ch) }
                                )
                            }
                        }

                        if (plSection.isNotEmpty()) {
                            item(key = "hdr_pl") {
                                Text(
                                    text = "🇵🇱 Polnisches TV (${plSection.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HerthaSkyAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(plSection, key = { "ch_pl_${it.id}" }) { ch ->
                                val channelEpgList = remember(upcomingEpg, ch) {
                                    upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                                }
                                val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                                val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }

                                OwlChannelRowCard(
                                    channel = ch,
                                    currentProg = currentProg,
                                    nextProg = nextProg,
                                    isSelected = activeChannel?.id == ch.id,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    onSelect = { selectedChannel = ch },
                                    onPlay = { onPlayChannel(ch) }
                                )
                            }
                        }

                        if (otherSection.isNotEmpty()) {
                            item(key = "hdr_other") {
                                Text(
                                    text = "Weitere Sender (${otherSection.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HerthaSkyAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(otherSection, key = { "ch_other_${it.id}" }) { ch ->
                                val channelEpgList = remember(upcomingEpg, ch) {
                                    upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                                }
                                val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                                val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }

                                OwlChannelRowCard(
                                    channel = ch,
                                    currentProg = currentProg,
                                    nextProg = nextProg,
                                    isSelected = activeChannel?.id == ch.id,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    onSelect = { selectedChannel = ch },
                                    onPlay = { onPlayChannel(ch) }
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { "ch_f_${it.id}" }) { ch ->
                            val isFirst = ch.id == filtered.firstOrNull()?.id
                            val channelEpgList = remember(upcomingEpg, ch) {
                                upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                            }
                            val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                            val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }

                            OwlChannelRowCard(
                                channel = ch,
                                currentProg = currentProg,
                                nextProg = nextProg,
                                isSelected = activeChannel?.id == ch.id,
                                nowMillis = nowMillis,
                                timeFormat = timeFormat,
                                modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                onSelect = { selectedChannel = ch },
                                onPlay = { onPlayChannel(ch) }
                            )
                        }
                    }
                }

                // RIGHT PANE: OwlTV EPG Details & Sequential Schedule for Selected Channel
                Surface(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    color = HerthaNavy,
                    border = BorderStroke(1.dp, HerthaBorderSubtle)
                ) {
                    if (activeChannel != null) {
                        val channelSchedule = remember(upcomingEpg, activeChannel) {
                            upcomingEpg.filter { matchesEpg(it, activeChannel) }.sortedBy { it.startTimeMillis }
                        }
                        val currentLiveShow = channelSchedule.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Header: Channel branding & quick actions
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(HerthaAbyss),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (activeChannel.logoUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = activeChannel.logoUrl,
                                                contentDescription = activeChannel.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(6.dp)
                                            )
                                        } else {
                                            Icon(Icons.Default.LiveTv, contentDescription = null, tint = HerthaSkyAccent)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeChannel.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = HerthaWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${StreamingWorlds.detectLanguage(activeChannel).label} · ${activeChannel.groupTitle}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HerthaSkyAccent
                                        )
                                    }
                                }
                            }

                            // Live-Vorschau des fokussierten Senders (stumm)
                            item {
                                LivePreviewPane(channel = activeChannel)
                            }

                            // Action buttons
                            item {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TvActionButton(
                                        label = "Vollbild abspielen",
                                        icon = Icons.Default.PlayArrow,
                                        selected = true,
                                        onClick = { onPlayChannel(activeChannel) },
                                        testTag = "owltv_play_btn"
                                    )
                                    TvActionButton(
                                        label = if (activeChannel.isFavorite) "Favorit ✓" else "Favorit",
                                        icon = if (activeChannel.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        accentColor = AmberGold.copy(alpha = 0.25f),
                                        selected = activeChannel.isFavorite,
                                        onClick = { onToggleFavorite(activeChannel) }
                                    )
                                    TvActionButton(
                                        label = "Aufnehmen",
                                        icon = Icons.Default.FiberManualRecord,
                                        accentColor = LiveRed.copy(alpha = 0.25f),
                                        onClick = { onStartRecording(activeChannel) }
                                    )
                                    val nextShow = channelSchedule.firstOrNull { it.startTimeMillis > nowMillis }
                                    if (nextShow != null) {
                                        TvActionButton(
                                            label = "Erinnern",
                                            icon = Icons.Default.Notifications,
                                            compact = true,
                                            onClick = { onScheduleReminder(activeChannel, nextShow) }
                                        )
                                        TvActionButton(
                                            label = "Sendung aufnehmen",
                                            icon = Icons.Default.FiberManualRecord,
                                            accentColor = LiveRed.copy(alpha = 0.25f),
                                            compact = true,
                                            onClick = { onScheduleRecording(activeChannel, nextShow) }
                                        )
                                    }
                                    TvActionButton(
                                        label = "Zu Multiview",
                                        icon = Icons.Default.GridView,
                                        onClick = { onAddToMultiview(activeChannel) }
                                    )
                                }
                            }

                            // Current live program showcase banner
                            item {
                                Surface(
                                    color = HerthaSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, HerthaFocusGlow.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                color = LiveRed,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "JETZT LIVE",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = HerthaWhite,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (currentLiveShow != null) {
                                                Text(
                                                    text = "${timeFormat.format(Date(currentLiveShow.startTimeMillis))} – ${timeFormat.format(Date(currentLiveShow.endTimeMillis))}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = HerthaFocusGlow
                                                )
                                                if (currentLiveShow.category.isNotBlank()) {
                                                    Text(
                                                        text = "· ${currentLiveShow.category}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = HerthaSkyAccent
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = currentLiveShow?.title ?: "Laufendes Fernsehprogramm",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = HerthaWhite,
                                            fontWeight = FontWeight.Bold
                                        )

                                        if (!currentLiveShow?.description.isNullOrBlank()) {
                                            Text(
                                                text = currentLiveShow!!.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = HerthaTextMuted
                                            )
                                        }

                                        if (currentLiveShow != null && currentLiveShow.endTimeMillis > currentLiveShow.startTimeMillis) {
                                            val ratio = ((nowMillis - currentLiveShow.startTimeMillis).toFloat() /
                                                (currentLiveShow.endTimeMillis - currentLiveShow.startTimeMillis).toFloat()).coerceIn(0f, 1f)
                                            LinearProgressIndicator(
                                                progress = { ratio },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(CircleShape),
                                                color = HerthaFocusGlow,
                                                trackColor = HerthaAbyss
                                            )
                                        }
                                    }
                                }
                            }

                            // EPG Day Schedule
                            item {
                                Text(
                                    text = "Tagesprogramm & EPG Übersicht",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HerthaWhite,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            if (channelSchedule.isEmpty()) {
                                item {
                                    Surface(
                                        color = HerthaSurface,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Keine Programmdaten für '${activeChannel.epgChannelId.ifBlank { activeChannel.name }}'",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = HerthaWhite
                                            )
                                            Text(
                                                text = "In den Einstellungen kannst du eine XMLTV EPG-URL für diesen Anbieter hinterlegen.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HerthaTextMuted
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(channelSchedule, key = { "epg_item_${it.id}_${it.startTimeMillis}" }) { prog ->
                                    val isLive = nowMillis in prog.startTimeMillis until prog.endTimeMillis
                                    Surface(
                                        onClick = {
                                            if (isLive) onPlayChannel(activeChannel)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isLive) HerthaRoyalBlue.copy(alpha = 0.35f) else HerthaSurface,
                                        border = BorderStroke(
                                            width = if (isLive) 1.5.dp else 1.dp,
                                            color = if (isLive) HerthaFocusGlow else HerthaBorderSubtle
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "${timeFormat.format(Date(prog.startTimeMillis))} – ${timeFormat.format(Date(prog.endTimeMillis))}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isLive) HerthaFocusGlow else HerthaSkyAccent,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (isLive) {
                                                    Surface(color = LiveRed, shape = RoundedCornerShape(4.dp)) {
                                                        Text(
                                                            text = "JETZT",
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = HerthaWhite,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                                if (prog.category.isNotBlank()) {
                                                    Text(
                                                        text = "· ${prog.category}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = HerthaTextMuted
                                                    )
                                                }
                                            }

                                            Text(
                                                text = prog.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = HerthaWhite,
                                                fontWeight = if (isLive) FontWeight.Bold else FontWeight.Normal
                                            )

                                            if (prog.description.isNotBlank()) {
                                                Text(
                                                    text = prog.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = HerthaTextMuted,
                                                    maxLines = 2,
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
        } else {
            // Mobile / Portrait view: Channels list with current program & expandable play
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { ch ->
                    val channelEpgList = remember(upcomingEpg, ch) {
                        upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                    }
                    val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                    val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }

                    OwlChannelRowCard(
                        channel = ch,
                        currentProg = currentProg,
                        nextProg = nextProg,
                        isSelected = false,
                        nowMillis = nowMillis,
                        timeFormat = timeFormat,
                        onSelect = { onPlayChannel(ch) },
                        onPlay = { onPlayChannel(ch) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OwlChannelRowCard(
    channel: ChannelEntity,
    currentProg: EpgProgramEntity?,
    nextProg: EpgProgramEntity?,
    isSelected: Boolean,
    nowMillis: Long,
    timeFormat: SimpleDateFormat,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onPlay: () -> Unit
) {
    val langTag = StreamingWorlds.detectLanguage(channel).shortTag

    TvFocusCard(
        onClick = onPlay,
        modifier = modifier.fillMaxWidth(),
        containerColor = if (isSelected) HerthaRoyalBlue.copy(alpha = 0.45f) else HerthaSurface,
        testTag = "owltv_ch_${channel.id}"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .clickable { onSelect() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(HerthaAbyss),
                contentAlignment = Alignment.Center
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                } else {
                    Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = HerthaSkyAccent)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = HerthaWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = HerthaNavy,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = langTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaSkyAccent,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    if (channel.isFavorite) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favorit",
                            tint = AmberGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                if (currentProg != null) {
                    Text(
                        text = "${timeFormat.format(Date(currentProg.startTimeMillis))} · ${currentProg.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HerthaFocusGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (currentProg.endTimeMillis > currentProg.startTimeMillis) {
                        val ratio = ((nowMillis - currentProg.startTimeMillis).toFloat() /
                            (currentProg.endTimeMillis - currentProg.startTimeMillis).toFloat()).coerceIn(0f, 1f)
                        Spacer(modifier = Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape),
                            color = HerthaFocusGlow,
                            trackColor = HerthaAbyss
                        )
                    }
                } else {
                    Text(
                        text = channel.groupTitle.ifBlank { "Live Stream" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = HerthaTextMuted,
                        maxLines = 1
                    )
                }

                if (nextProg != null) {
                    Text(
                        text = "Danach: ${timeFormat.format(Date(nextProg.startTimeMillis))} · ${nextProg.title}",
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

private fun matchesEpg(prog: EpgProgramEntity, channel: ChannelEntity): Boolean {
    if (channel.epgChannelId.isNotBlank() &&
        prog.epgChannelId.equals(channel.epgChannelId, ignoreCase = true)
    ) {
        return true
    }
    val cleanChannel = channel.name.replace(" ", "").lowercase()
    val cleanProgId = prog.epgChannelId.replace(" ", "").lowercase()
    return cleanProgId.isNotBlank() && (cleanChannel.contains(cleanProgId) || cleanProgId.contains(cleanChannel))
}
