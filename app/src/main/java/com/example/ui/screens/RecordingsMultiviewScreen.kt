package com.example.ui.screens

import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.RecordingStatus
import com.example.data.network.OfflineDownload
import com.example.data.network.StreamingWorlds
import com.example.ui.components.FlexibleSplitBar
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaFocusGlow
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordingsMultiviewScreen(
    liveChannels: List<ChannelEntity>,
    multiviewChannels: List<ChannelEntity>,
    recordings: List<RecordingEntity>,
    useTextureView: Boolean,
    onEnsureMultiviewSeeded: (Int) -> Unit,
    onSetMultiviewSlot: (index: Int, channel: ChannelEntity) -> Unit,
    onRemoveFromMultiview: (Long) -> Unit,
    onPlayFullscreen: (ChannelEntity) -> Unit,
    onStartRecording: (ChannelEntity) -> Unit,
    onStopRecording: (Long) -> Unit,
    onPlayRecordingFile: (url: String, title: String) -> Unit,
    onDeleteRecording: (RecordingEntity) -> Unit,
    offlineDownloads: List<OfflineDownload> = emptyList(),
    onDeleteOffline: (Long) -> Unit = {},
    onPlayOffline: (OfflineDownload) -> Unit = {}
) {
    var mode by remember { mutableStateOf("Multiview") }
    var activeSlotIndex by remember { mutableIntStateOf(0) }
    var targetGridCount by remember { mutableIntStateOf(2) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    LaunchedEffect(liveChannels.size, targetGridCount) {
        if (liveChannels.isNotEmpty() && multiviewChannels.size < targetGridCount) {
            onEnsureMultiviewSeeded(targetGridCount)
        }
    }

    val slots = remember(multiviewChannels, liveChannels, targetGridCount) {
        val base = multiviewChannels.ifEmpty { liveChannels.take(targetGridCount) }
        base.take(4)
    }

    val safeActiveSlot = activeSlotIndex.coerceIn(0, (slots.size - 1).coerceAtLeast(0))
    val activeSlotChannel = slots.getOrNull(safeActiveSlot)
    val sortedLive = remember(liveChannels) { StreamingWorlds.sortLiveChannelsForTvMenu(liveChannels) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitleRow(
            title = "Multiview & Aufnahmen (DVR)",
            subtitle = "Bis zu 4 Live-Streams gleichzeitig (adaptive Fire-TV Bitrate) & echte HLS/TS-Aufnahmen"
        )

        FlexibleSplitBar(
            minSplitWidth = 640.dp,
            startContent = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvFilterChip(
                        label = "Multiview (${slots.size}/4)",
                        selected = mode == "Multiview",
                        icon = Icons.Default.GridView,
                        onClick = { mode = "Multiview" },
                        modifier = Modifier.focusRequester(firstFocus),
                        testTag = "tab_multiview"
                    )
                    TvFilterChip(
                        label = "Aufnahmen (${recordings.size})",
                        selected = mode == "Aufnahmen",
                        icon = Icons.Default.FiberManualRecord,
                        onClick = { mode = "Aufnahmen" },
                        testTag = "tab_recordings"
                    )
                }
            },
            endContent = {
                if (mode == "Multiview" && slots.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFilterChip(
                            label = "2er Ansicht",
                            selected = targetGridCount == 2 && slots.size <= 2,
                            onClick = {
                                targetGridCount = 2
                                if (slots.size > 2) {
                                    slots.drop(2).forEach { onRemoveFromMultiview(it.id) }
                                } else {
                                    onEnsureMultiviewSeeded(2)
                                }
                            }
                        )
                        TvFilterChip(
                            label = "4er Ansicht",
                            selected = targetGridCount == 4 || slots.size > 2,
                            onClick = {
                                targetGridCount = 4
                                onEnsureMultiviewSeeded(4)
                            }
                        )
                        if (activeSlotChannel != null) {
                            TvActionButton(
                                label = "Rec Slot ${safeActiveSlot + 1}",
                                icon = Icons.Default.FiberManualRecord,
                                accentColor = LiveRed.copy(alpha = 0.28f),
                                compact = true,
                                onClick = { onStartRecording(activeSlotChannel) }
                            )
                            TvActionButton(
                                label = "Vollbild",
                                icon = Icons.Default.Fullscreen,
                                selected = true,
                                compact = true,
                                onClick = { onPlayFullscreen(activeSlotChannel) }
                            )
                        }
                    }
                }
            }
        )

        if (mode == "Multiview") {
            if (slots.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Keine Live-Sender für Multiview verfügbar.", color = HerthaTextMuted)
                }
            } else {
                // Slot selector + Channel assignment strip
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slots.forEachIndexed { idx, _ ->
                        TvFilterChip(
                            label = "Slot ${idx + 1} (Ton)",
                            selected = safeActiveSlot == idx,
                            icon = if (safeActiveSlot == idx) Icons.AutoMirrored.Filled.VolumeUp else null,
                            onClick = { activeSlotIndex = idx }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sortedLive.take(24), key = { "mv_pick_${it.id}" }) { ch ->
                        TvFilterChip(
                            label = "Slot ${safeActiveSlot + 1} → ${ch.name}",
                            selected = activeSlotChannel?.id == ch.id,
                            onClick = { onSetMultiviewSlot(safeActiveSlot, ch) }
                        )
                    }
                }

                val isFourTileGrid = slots.size > 2
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val topRow = slots.take(2)
                    val bottomRow = slots.drop(2).take(2)

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        topRow.forEachIndexed { idx, ch ->
                            MultiviewTile(
                                slotIndex = idx,
                                channel = ch,
                                totalTileCount = slots.size,
                                isAudioActive = safeActiveSlot == idx,
                                useTextureView = useTextureView,
                                onFocusAudio = { activeSlotIndex = idx },
                                onFullscreen = { onPlayFullscreen(ch) },
                                onRemoveSlot = if (slots.size > 1) {
                                    { onRemoveFromMultiview(ch.id) }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (isFourTileGrid && bottomRow.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            bottomRow.forEachIndexed { idx, ch ->
                                val slotIdx = idx + 2
                                MultiviewTile(
                                    slotIndex = slotIdx,
                                    channel = ch,
                                    totalTileCount = slots.size,
                                    isAudioActive = safeActiveSlot == slotIdx,
                                    useTextureView = useTextureView,
                                    onFocusAudio = { activeSlotIndex = slotIdx },
                                    onFullscreen = { onPlayFullscreen(ch) },
                                    onRemoveSlot = { onRemoveFromMultiview(ch.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Sofort-Aufnahme starten:",
                style = MaterialTheme.typography.titleMedium,
                color = HerthaSkyAccent
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sortedLive.take(20), key = { "rec_start_${it.id}" }) { ch ->
                    TvActionButton(
                        label = "Rec: ${ch.name}",
                        icon = Icons.Default.FiberManualRecord,
                        accentColor = LiveRed.copy(alpha = 0.25f),
                        onClick = { onStartRecording(ch) }
                    )
                }
            }

            val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY) }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (offlineDownloads.isNotEmpty()) {
                    item(key = "hdr_downloads") {
                        Text(
                            text = "Downloads (offline)",
                            style = MaterialTheme.typography.titleMedium,
                            color = HerthaWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(offlineDownloads, key = { "dl_${it.channelId}" }) { dl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HerthaSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FlexibleSplitBar(
                                minSplitWidth = 520.dp,
                                modifier = Modifier.padding(14.dp),
                                startContent = {
                                    Column {
                                        Text(text = dl.name, style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                                        Text(
                                            text = "${"%.1f".format(dl.sizeBytes / 1024f / 1024f)} MB",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HerthaTextMuted
                                        )
                                    }
                                },
                                endContent = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TvActionButton(
                                            label = "Abspielen",
                                            icon = Icons.Default.PlayArrow,
                                            compact = true,
                                            selected = true,
                                            onClick = { onPlayOffline(dl) }
                                        )
                                        TvActionButton(
                                            label = "Löschen",
                                            icon = Icons.Default.Delete,
                                            compact = true,
                                            onClick = { onDeleteOffline(dl.channelId) }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                if (recordings.isEmpty() && offlineDownloads.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HerthaSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Noch keine Aufnahmen vorhanden. Wähle oben einen Sender oder drücke im Live-TV-Player auf „Aufnehmen“.",
                                color = HerthaTextMuted,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(recordings, key = { it.id }) { rec ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HerthaSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FlexibleSplitBar(
                                minSplitWidth = 520.dp,
                                modifier = Modifier.padding(14.dp),
                                startContent = {
                                    Column {
                                        Text(
                                            text = "${rec.channelName} · ${rec.status.name}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = when (rec.status) {
                                                RecordingStatus.RECORDING -> LiveRed
                                                RecordingStatus.COMPLETED -> PitchEmerald
                                                else -> HerthaSkyAccent
                                            }
                                        )
                                        Text(
                                            text = "${sdf.format(Date(rec.startTimeMillis))} · ${(rec.fileSizeBytes / 1024f / 1024f).let { "%.2f MB".format(it) }}",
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
                                        if (rec.status == RecordingStatus.RECORDING) {
                                            TvActionButton(
                                                label = "Stopp",
                                                icon = Icons.Default.Stop,
                                                selected = true,
                                                accentColor = LiveRed,
                                                compact = true,
                                                onClick = { onStopRecording(rec.id) }
                                            )
                                        } else if (rec.filePath.isNotBlank() && File(rec.filePath).exists()) {
                                            TvActionButton(
                                                label = "Abspielen",
                                                icon = Icons.Default.PlayArrow,
                                                selected = true,
                                                compact = true,
                                                onClick = {
                                                    onPlayRecordingFile(
                                                        File(rec.filePath).toURI().toString(),
                                                        rec.programTitle
                                                    )
                                                }
                                            )
                                        }
                                        TvActionButton(
                                            label = "Löschen",
                                            icon = Icons.Default.Delete,
                                            compact = true,
                                            onClick = { onDeleteRecording(rec) }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MultiviewTile(
    slotIndex: Int,
    channel: ChannelEntity,
    totalTileCount: Int,
    isAudioActive: Boolean,
    useTextureView: Boolean,
    onFocusAudio: () -> Unit,
    onFullscreen: () -> Unit,
    onRemoveSlot: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tileError by remember(slotIndex, channel.id, channel.streamUrl) { mutableStateOf<String?>(null) }
    var isBuffering by remember(slotIndex, channel.id, channel.streamUrl) { mutableStateOf(true) }

    val player = remember(slotIndex, channel.id, channel.streamUrl, totalTileCount) {
        val factory = DefaultRenderersFactory(context).apply {
            setEnableDecoderFallback(true)
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        }
        val trackSelector = DefaultTrackSelector(context).apply {
            val maxW = if (totalTileCount > 2) 854 else 1280
            val maxH = if (totalTileCount > 2) 480 else 720
            val maxBitrate = if (totalTileCount > 2) 1_400_000 else 2_500_000
            parameters = buildUponParameters()
                .setMaxVideoSize(maxW, maxH)
                .setMaxVideoBitrate(maxBitrate)
                .build()
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(2000, 8000, 1000, 1500)
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 11; AFTMM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
        val dsFactory = DefaultDataSource.Factory(context, httpFactory)

        ExoPlayer.Builder(context, factory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dsFactory))
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        isBuffering = false
                        tileError = "Stream nicht verfügbar (${error.errorCodeName})"
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        isBuffering = playbackState == Player.STATE_BUFFERING
                        if (playbackState == Player.STATE_READY) {
                            tileError = null
                        }
                    }
                })
                volume = if (isAudioActive) 1f else 0f
                setMediaItem(MediaItem.fromUri(channel.streamUrl))
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(player, isAudioActive) {
        player.volume = if (isAudioActive) 1f else 0f
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    TvFocusCard(
        onClick = {
            if (isAudioActive) onFullscreen() else onFocusAudio()
        },
        modifier = modifier.fillMaxSize(),
        containerColor = if (isAudioActive) HerthaFocusGlow.copy(alpha = 0.25f) else HerthaNavy
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val res = if (useTextureView) R.layout.view_player_texture else R.layout.view_player_surface
                    (LayoutInflater.from(ctx).inflate(res, null) as PlayerView).apply {
                        this.player = player
                        isFocusable = false
                        isFocusableInTouchMode = false
                    }
                },
                update = { view ->
                    if (view.player !== player) view.player = player
                }
            )

            if (isBuffering && tileError == null) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.Center),
                    color = HerthaElectricBlue,
                    strokeWidth = 2.5.dp
                )
            }

            if (tileError != null) {
                Surface(
                    color = HerthaAbyss.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = tileError!!,
                        color = LiveRed,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "S${slotIndex + 1}",
                        color = HerthaSkyAccent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (isAudioActive) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Ton aktiv",
                            tint = PitchEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = channel.name,
                        color = HerthaWhite,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 180.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isAudioActive) {
                    Surface(
                        color = HerthaNavy.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "OK für Vollbild",
                                tint = HerthaSkyAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("OK = Vollbild", color = HerthaWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (onRemoveSlot != null) {
                    Surface(
                        onClick = onRemoveSlot,
                        color = HerthaAbyss.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Slot entfernen",
                            tint = HerthaTextMuted,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
