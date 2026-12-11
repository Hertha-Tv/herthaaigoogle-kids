package com.example.ui.screens

import android.app.Activity
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.network.OfflineDownload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.local.RecordingEntity
import com.example.data.local.RecordingStatus
import com.example.data.preferences.AppSettings
import com.example.ui.components.FlexibleSplitBar
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaSurfaceElevated
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald
import kotlinx.coroutines.delay

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    initialChannel: ChannelEntity?,
    directUrl: String,
    directTitle: String,
    allLiveChannels: List<ChannelEntity>,
    recordings: List<RecordingEntity>,
    offlineDownloads: List<OfflineDownload> = emptyList(),
    settings: AppSettings,
    onProgressSaved: (channelId: Long, posMs: Long, durMs: Long) -> Unit,
    onStartRecording: (ChannelEntity) -> Unit,
    onStopRecording: (Long) -> Unit,
    onBack: () -> Unit,
    onZoomModeChanged: (Int) -> Unit = {},
    preferredLanguage: String = "Alle"
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentChannel by remember { mutableStateOf(initialChannel) }
    LaunchedEffect(initialChannel?.id) {
        if (currentChannel == null && initialChannel != null) {
            currentChannel = initialChannel
        }
    }

    val offlinePath = remember(currentChannel?.id, currentChannel?.contentType, offlineDownloads) {
        val ch = currentChannel
        if (ch != null && ch.contentType != ContentType.LIVE) {
            offlineDownloads.firstOrNull { it.channelId == ch.id }?.file?.absolutePath
        } else null
    }
    val activeUrl = offlinePath?.let { "file://$it" } ?: currentChannel?.streamUrl ?: directUrl
    val activeTitle = currentChannel?.name ?: directTitle.ifBlank { "HomeTV Player" }
    val isLiveChannel = currentChannel?.contentType == ContentType.LIVE

    val activeRecording = remember(recordings, activeUrl) {
        recordings.firstOrNull {
            it.status == RecordingStatus.RECORDING &&
                it.streamUrl.equals(activeUrl, ignoreCase = true)
        }
    }

    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var videoResolution by remember { mutableStateOf("Warte auf Videobild…") }
    var resizeModeIndex by remember { mutableIntStateOf(settings.playerZoomMode.coerceIn(0, 2)) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var subtitleEnabled by remember { mutableStateOf(false) }
    var liveOffsetSeconds by remember { mutableLongStateOf(0L) }
    var showSlidesaver by remember { mutableStateOf(false) }
    var slideshowIndex by remember { mutableIntStateOf(0) }
    val slideshowItems = remember(allLiveChannels) {
        allLiveChannels.filter { it.logoUrl.isNotBlank() }.take(24)
    }

    val controlsFocusRequester = remember { FocusRequester() }
    val rootFocusRequester = remember { FocusRequester() }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Original",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Vollbild",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom 16:9"
    )

    // Build Media3 ExoPlayer with back-buffer for Live-TV Pause / Timeshift & Fire TV hardware decoder fallback
    val exoPlayer = remember(settings.enableDecoderFallback, settings.bufferProfile, isLiveChannel, preferredLanguage) {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setEnableDecoderFallback(settings.enableDecoderFallback)
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                settings.bufferProfile.minBufferMs,
                maxOf(settings.bufferProfile.maxBufferMs, 45_000),
                settings.bufferProfile.playbackMs,
                settings.bufferProfile.playbackMs * 2
            )
            .setBackBuffer(if (isLiveChannel) 180_000 else 0, isLiveChannel) // Timeshift fuer Live-TV, kein VOD-Speicherballast
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 11; AFTMM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        val trackSelector = DefaultTrackSelector(context).apply {
            val lang = when (preferredLanguage) {
                "Deutsch" -> "de"
                "Polnisch" -> "pl"
                else -> null
            }
            if (lang != null) {
                setParameters(buildUponParameters().setPreferredAudioLanguage(lang).setPreferredTextLanguage(lang))
            }
        }
        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .build()
    }

    var attachedPlayerView by remember(exoPlayer) { mutableStateOf<PlayerView?>(null) }

    // Keep screen on during playback
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Track live-edge offset & periodically save VOD progress
    LaunchedEffect(exoPlayer, activeUrl) {
        while (true) {
            delay(1000L)
            if (isLiveChannel && exoPlayer.isCurrentMediaItemLive) {
                val offset = exoPlayer.currentLiveOffset
                liveOffsetSeconds = if (offset != C.TIME_UNSET && offset > 0L) offset / 1000L else 0L
            } else {
                liveOffsetSeconds = 0L
            }
        }
    }

    // Persist VOD position while playback is active, so force-closes and crashes lose only a few seconds.
    LaunchedEffect(exoPlayer, activeUrl, currentChannel?.id) {
        while (true) {
            delay(5_000L)
            val channel = currentChannel ?: continue
            if (channel.contentType != ContentType.LIVE && exoPlayer.mediaItemCount > 0) {
                val duration = exoPlayer.duration
                if (duration > 0L) {
                    onProgressSaved(channel.id, exoPlayer.currentPosition, duration)
                }
            }
        }
    }

    // Lifecycle & Player Listener
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoResolution = "${videoSize.width}x${videoSize.height}"
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = "Wiedergabefehler (${error.errorCodeName}): ${error.message ?: "Stream nicht erreichbar"}"
            }
        }
        exoPlayer.addListener(listener)

        var resumeAfterBackground = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    resumeAfterBackground = exoPlayer.playWhenReady
                    currentChannel?.takeIf { it.contentType != ContentType.LIVE }?.let { ch ->
                        onProgressSaved(ch.id, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    }
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (resumeAfterBackground) {
                        exoPlayer.playWhenReady = true
                    }
                    resumeAfterBackground = false
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            currentChannel?.takeIf { it.contentType != ContentType.LIVE }?.let { ch ->
                onProgressSaved(ch.id, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            attachedPlayerView?.let { view ->
                if (view.player === exoPlayer) view.player = null
            }
            exoPlayer.pause()
            exoPlayer.release()
        }
    }

    // A replacement player also needs its media, even when the URL is unchanged.
    LaunchedEffect(exoPlayer, activeUrl) {
        if (activeUrl.isNotBlank()) {
            playerError = null
            isBuffering = true
            val mediaItem = MediaItem.fromUri(activeUrl)
            val resumePos = currentChannel
                ?.takeIf { it.contentType != ContentType.LIVE }
                ?.resumePositionMs
                ?.coerceAtLeast(0L)
                ?: 0L
            if (resumePos > 1_000L) {
                exoPlayer.setMediaItem(mediaItem, resumePos)
            } else {
                exoPlayer.setMediaItem(mediaItem)
            }
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    // Auto-hide controls after 6.5 seconds while playing (stay visible when paused!)
    LaunchedEffect(showControls, isPlaying) {
        if (showControls) {
            runCatching { controlsFocusRequester.requestFocus() }
            if (isPlaying) {
                delay(6500)
                showControls = false
                runCatching { rootFocusRequester.requestFocus() }
            }
        } else {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    // Bildschirmschoner: nach 25 s Pause laufen Senderlogos als Diashow.
    LaunchedEffect(isPlaying) {
        if (isPlaying) showSlidesaver = false
        if (!isPlaying && slideshowItems.isNotEmpty()) {
            delay(25_000L)
            if (!isPlaying) showSlidesaver = true
        }
    }

    LaunchedEffect(showSlidesaver, slideshowItems) {
        if (showSlidesaver) {
            while (true) {
                delay(4000L)
                if (slideshowItems.isNotEmpty()) {
                    slideshowIndex = (slideshowIndex + 1) % slideshowItems.size
                }
            }
        }
    }

    // Schlaf-Timer: nach Ablauf pausieren und Steuerung einblenden.
    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            exoPlayer.pause()
            showControls = true
        }
    }

    val switchChannelByOffset: (Int) -> Unit = { offset ->
        val cur = currentChannel
        if (cur != null && allLiveChannels.isNotEmpty()) {
            val idx = allLiveChannels.indexOfFirst { it.id == cur.id }
            if (idx >= 0) {
                val nextIdx = (idx + offset + allLiveChannels.size) % allLiveChannels.size
                currentChannel = allLiveChannels[nextIdx]
                showControls = true
            }
        }
    }

    val togglePlayPause: () -> Unit = {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            showControls = true
        } else {
            exoPlayer.play()
        }
    }

    BackHandler {
        onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionCenter, Key.Enter -> {
                        if (showSlidesaver) {
                            showSlidesaver = false
                            true
                        } else if (!showControls) {
                            showControls = true
                            true
                        } else {
                            false
                        }
                    }
                    Key.MediaPlayPause, Key.Spacebar -> {
                        togglePlayPause()
                        true
                    }
                    Key.ChannelUp -> {
                        switchChannelByOffset(-1)
                        true
                    }
                    Key.ChannelDown -> {
                        switchChannelByOffset(1)
                        true
                    }
                    Key.DirectionUp -> {
                        if (!showControls) {
                            switchChannelByOffset(-1)
                            true
                        } else false
                    }
                    Key.DirectionDown -> {
                        if (!showControls) {
                            switchChannelByOffset(1)
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        if (!showControls) {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 30_000L).coerceAtLeast(0L))
                            showControls = true
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (!showControls) {
                            exoPlayer.seekTo(exoPlayer.currentPosition + 30_000L)
                            showControls = true
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val layoutRes = if (settings.useTextureView) {
                    R.layout.view_player_texture
                } else {
                    R.layout.view_player_surface
                }
                (LayoutInflater.from(ctx).inflate(layoutRes, null) as PlayerView).apply {
                    attachedPlayerView = this
                    player = exoPlayer
                    resizeMode = resizeModes[resizeModeIndex].first
                    isFocusable = false
                    isFocusableInTouchMode = false
                }
            },
            update = { view ->
                attachedPlayerView = view
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                view.resizeMode = resizeModes[resizeModeIndex].first
            }
        )

        if (isBuffering && playerError == null) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = HerthaElectricBlue
            )
        }

        if (playerError != null) {
            Surface(
                color = HerthaAbyss.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = playerError!!,
                        style = MaterialTheme.typography.titleMedium,
                        color = LiveRed
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            label = "Erneut versuchen",
                            selected = true,
                            onClick = {
                                playerError = null
                                exoPlayer.prepare()
                                exoPlayer.play()
                            }
                        )
                        if (allLiveChannels.size > 1) {
                            TvActionButton(
                                label = "Nächster Sender",
                                onClick = { switchChannelByOffset(1) }
                            )
                        }
                        TvActionButton(
                            label = "Zurück",
                            onClick = onBack
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                HerthaAbyss.copy(alpha = 0.85f),
                                Color.Transparent,
                                HerthaAbyss.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                // Top Bar (FlexibleSplitBar prevents title & status badge collisions on any aspect ratio)
                FlexibleSplitBar(
                    minSplitWidth = 600.dp,
                    modifier = Modifier.align(Alignment.TopCenter),
                    startContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TvActionButton(
                                label = "Zurück",
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                compact = true,
                                onClick = onBack,
                                testTag = "player_back_btn"
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = activeTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = HerthaWhite
                                )
                                Text(
                                    text = "${if (settings.useTextureView) "TextureView (Fire TV)" else "SurfaceView"} · $videoResolution",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PitchEmerald
                                )
                            }
                        }
                    },
                    endContent = {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (activeRecording != null) {
                                Surface(
                                    color = LiveRed,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "● REC ${(activeRecording.fileSizeBytes / 1024f / 1024f).let { "%.1f MB".format(it) }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaWhite,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            if (isLiveChannel) {
                                Surface(
                                    color = if (!isPlaying || liveOffsetSeconds > 12L) AmberGold else LiveRed,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = when {
                                            !isPlaying -> "PAUSIERT · TIMESHIFT"
                                            liveOffsetSeconds > 12L -> "TIMESHIFT -${liveOffsetSeconds}s"
                                            else -> "● LIVE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!isPlaying || liveOffsetSeconds > 12L) HerthaAbyss else HerthaWhite,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Surface(
                                color = HerthaSurface.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = settings.bufferProfile.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HerthaSkyAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                )

                // Bottom Controls + Recording + Timeshift Live Edge + Centered Playback controls + IPTV Channel Icons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Vorgeschlagene Sender als Icons (mit echten IPTV Sender-Logos)
                    if (allLiveChannels.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Vorgeschlagene Sender (IPTV)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HerthaTextMuted
                                )
                                if (currentChannel != null) {
                                    Text(
                                        text = " · ${currentChannel!!.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaSkyAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                contentPadding = PaddingValues(horizontal = 24.dp)
                            ) {
                                items(allLiveChannels.take(24), key = { "zap_${it.id}" }) { ch ->
                                    val isSelected = currentChannel?.id == ch.id
                                    TvFocusCard(
                                        onClick = { currentChannel = ch },
                                        modifier = Modifier.size(width = 64.dp, height = 54.dp),
                                        testTag = "zap_ch_${ch.id}"
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(if (isSelected) HerthaRoyalBlue else HerthaSurfaceElevated)
                                                .padding(6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!ch.logoUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = ch.logoUrl,
                                                    contentDescription = ch.name,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(6.dp)),
                                                    contentScale = ContentScale.Fit
                                                )
                                            } else {
                                                Text(
                                                    text = ch.name.take(3).uppercase(),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) HerthaWhite else HerthaSkyAccent
                                                )
                                            }
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(7.dp)
                                                        .background(PitchEmerald, CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Haupt-Wiedergabesteuerung: ZENTRIERT (30s zurück - Play / Pause - 30s vorwärts)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvActionButton(
                            label = "Vorheriger",
                            icon = Icons.Default.SkipPrevious,
                            compact = true,
                            onClick = { switchChannelByOffset(-1) },
                            testTag = "player_prev_channel_btn"
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        TvActionButton(
                            label = "-30s",
                            icon = Icons.Default.Replay30,
                            selected = false,
                            onClick = {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 30_000L).coerceAtLeast(0L))
                            },
                            testTag = "player_seek_back_30"
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        TvActionButton(
                            label = if (isPlaying) "Pause" else "Abspielen",
                            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            selected = true,
                            accentColor = HerthaElectricBlue,
                            onClick = togglePlayPause,
                            modifier = Modifier.focusRequester(controlsFocusRequester),
                            testTag = "player_play_pause_btn"
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        TvActionButton(
                            label = "+30s",
                            icon = Icons.Default.Forward30,
                            selected = false,
                            onClick = {
                                exoPlayer.seekTo(exoPlayer.currentPosition + 30_000L)
                            },
                            testTag = "player_seek_forward_30"
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        TvActionButton(
                            label = "Nächster",
                            icon = Icons.Default.SkipNext,
                            compact = true,
                            onClick = { switchChannelByOffset(1) },
                            testTag = "player_next_channel_btn"
                        )
                    }

                    // Sekundäre Steuerungsoptionen: ZENTRIERT (Zu Live, Aufnahme, Seitenverhältnis, Untertitel)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLiveChannel && (!isPlaying || liveOffsetSeconds > 8L)) {
                            TvActionButton(
                                label = if (liveOffsetSeconds > 0) "Zu Live (−${liveOffsetSeconds / 60} Min.)" else "Zu Live",
                                icon = Icons.Default.LiveTv,
                                selected = true,
                                compact = true,
                                accentColor = LiveRed,
                                onClick = {
                                    exoPlayer.seekToDefaultPosition()
                                    exoPlayer.play()
                                },
                                testTag = "player_jump_live_btn"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        val recChannel = currentChannel
                        if (recChannel != null) {
                            TvActionButton(
                                label = if (activeRecording != null) "REC stoppen" else "Aufnehmen",
                                icon = if (activeRecording != null) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                                selected = activeRecording != null,
                                compact = true,
                                accentColor = LiveRed,
                                onClick = {
                                    if (activeRecording != null) {
                                        onStopRecording(activeRecording.id)
                                    } else {
                                        onStartRecording(recChannel)
                                    }
                                },
                                testTag = "player_record_btn"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        TvActionButton(
                            label = resizeModes[resizeModeIndex].second,
                            icon = Icons.Default.AspectRatio,
                            compact = true,
                            onClick = {
                                val next = (resizeModeIndex + 1) % resizeModes.size
                                resizeModeIndex = next
                                onZoomModeChanged(next)
                            },
                            testTag = "player_aspect_ratio_btn"
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        TvActionButton(
                            label = if (subtitleEnabled) "UT: An" else "UT: Aus",
                            icon = Icons.Default.Subtitles,
                            selected = subtitleEnabled,
                            compact = true,
                            onClick = {
                                subtitleEnabled = !subtitleEnabled
                                val params = exoPlayer.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitleEnabled)
                                    .build()
                                exoPlayer.trackSelectionParameters = params
                            },
                            testTag = "player_subtitles_btn"
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        TvActionButton(
                            label = "Schlaf-Timer: ${if (sleepTimerMinutes == 0) "Aus" else "${sleepTimerMinutes} Min."}",
                            compact = true,
                            selected = sleepTimerMinutes > 0,
                            onClick = {
                                val opts = listOf(0, 15, 30, 60)
                                sleepTimerMinutes = opts[(opts.indexOf(sleepTimerMinutes) + 1) % opts.size]
                            },
                            testTag = "player_sleep_timer_btn"
                        )
                    }
                }
            }
        }
    }
        if (showSlidesaver && slideshowItems.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .clickable { showSlidesaver = false },
                contentAlignment = Alignment.Center
            ) {
                val current = slideshowItems[slideshowIndex % slideshowItems.size]
                AsyncImage(
                    model = current.logoUrl,
                    contentDescription = current.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(current.name, style = MaterialTheme.typography.headlineSmall, color = HerthaWhite, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Bildschirmschoner – OK oder Tippen zum Fortfahren", style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                }
            }
        }
}
