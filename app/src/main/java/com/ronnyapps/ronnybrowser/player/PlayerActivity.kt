package com.ronnyapps.ronnybrowser.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.ronnyapps.ronnybrowser.RonnyBrowserApp
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.media.DetectedMedia
import com.ronnyapps.ronnybrowser.media.MediaHttpClient
import com.ronnyapps.ronnybrowser.media.MediaKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

private enum class AspectMode(val label: String, val resizeMode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Fill", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM)
}

private data class SubtitleOption(
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int
)

@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    private var playerRef: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var videoAspectRatio: Float = 16f / 9f
    private var isInPip by mutableStateOf(false)
    private var backgroundAudioEnabled = true

    private var sourceUrl: String = ""
    private var videoTitle: String = "Video"
    private var headersJson: String = "{}"
    private var pageUrl: String = ""
    private var isLocalFile: Boolean = false
    private var isHlsHint: Boolean = false

    companion object {
        const val EXTRA_URL = "extra_url"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_HEADERS_JSON = "extra_headers_json"
        const val EXTRA_PAGE_URL = "extra_page_url"
        const val EXTRA_IS_LOCAL = "extra_is_local"
        const val EXTRA_IS_HLS = "extra_is_hls"

        fun launch(
            context: Context,
            url: String,
            title: String,
            headers: Map<String, String> = emptyMap(),
            pageUrl: String = "",
            isLocal: Boolean = false,
            isHls: Boolean = false
        ) {
            val obj = JSONObject()
            headers.forEach { (k, v) -> if (v.isNotBlank()) obj.put(k, v) }
            val intent = Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_HEADERS_JSON, obj.toString())
                putExtra(EXTRA_PAGE_URL, pageUrl)
                putExtra(EXTRA_IS_LOCAL, isLocal)
                putExtra(EXTRA_IS_HLS, isHls)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        sourceUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        videoTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Ronny Player" }
        headersJson = intent.getStringExtra(EXTRA_HEADERS_JSON).orEmpty()
        pageUrl = intent.getStringExtra(EXTRA_PAGE_URL).orEmpty()
        isLocalFile = intent.getBooleanExtra(EXTRA_IS_LOCAL, false) || sourceUrl.startsWith("file://")
        isHlsHint = intent.getBooleanExtra(EXTRA_IS_HLS, false) || sourceUrl.lowercase().contains(".m3u8")

        if (sourceUrl.isBlank()) {
            Toast.makeText(this, "Invalid video URL", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val app = application as RonnyBrowserApp
        val headers = DetectedMedia.headersFromJson(headersJson)

        val player = buildPlayer(headers).also {
            playerRef = it
            it.addListener(object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        videoAspectRatio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) /
                            videoSize.height.toFloat()
                    }
                }
            })
        }

        mediaSession = MediaSession.Builder(this, player).build()

        val mediaUri = if (isLocalFile && !sourceUrl.startsWith("file://") && !sourceUrl.startsWith("content://")) {
            Uri.fromFile(File(sourceUrl))
        } else {
            Uri.parse(sourceUrl)
        }

        val mediaItem = MediaItem.Builder()
            .setUri(mediaUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(videoTitle)
                    .build()
            )
            .build()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsState(
                initial = com.ronnyapps.ronnybrowser.data.repository.BrowserSettings()
            )
            backgroundAudioEnabled = settings.backgroundAudioPlayback
            val accentColor = Color(settings.accentPreset.primaryHex)

            PlayerScreen(
                player = player,
                title = videoTitle,
                isLocal = isLocalFile,
                isInPip = isInPip,
                seekIntervalSec = settings.seekIntervalSeconds,
                accentColor = accentColor,
                onBack = { finish() },
                onEnterPip = { enterPip() },
                onToggleOrientation = { toggleManualOrientation() },
                onAdjustBrightness = { level -> setWindowBrightness(level) },
                getWindowBrightness = { getWindowBrightness() },
                onDownloadRemote = {
                    val kind = when {
                        isHlsHint || sourceUrl.lowercase().contains(".m3u8") -> MediaKind.HLS
                        sourceUrl.lowercase().contains(".mpd") -> MediaKind.DASH
                        else -> MediaKind.VIDEO_DIRECT
                    }
                    val detected = DetectedMedia(
                        url = sourceUrl,
                        title = videoTitle,
                        pageUrl = pageUrl,
                        kind = kind,
                        mimeType = if (kind == MediaKind.HLS) "application/vnd.apple.mpegurl" else "video/mp4",
                        extension = if (kind == MediaKind.HLS) "m3u8" else "mp4",
                        headers = headers
                    )
                    app.downloadEngine.enqueue(detected)
                    Toast.makeText(this, "Downloading to Private Vault", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    private fun buildPlayer(headers: Map<String, String>): ExoPlayer {
        val okHttpFactory = OkHttpDataSource.Factory(MediaHttpClient.client)
            .setUserAgent(headers["User-Agent"] ?: "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
            .apply {
                val filtered = headers.filterKeys {
                    !it.equals("Host", true) && !it.equals("Content-Length", true)
                }
                if (filtered.isNotEmpty()) setDefaultRequestProperties(filtered)
            }
        val dataSourceFactory = DefaultDataSource.Factory(this, okHttpFactory)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        return ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    private fun toggleManualOrientation() {
        val currentOrient = resources.configuration.orientation
        requestedOrientation = if (currentOrient == Configuration.ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun getWindowBrightness(): Float {
        val b = window.attributes.screenBrightness
        return if (b in 0.01f..1f) b else 0.5f
    }

    private fun setWindowBrightness(level: Float) {
        val lp = window.attributes
        lp.screenBrightness = level.coerceIn(0.01f, 1f)
        window.attributes = lp
    }

    private fun enterPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val safeRatio = videoAspectRatio.coerceIn(0.45f, 2.3f)
            val rational = Rational((safeRatio * 1000).toInt(), 1000)
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(rational)
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
        if (!isInPictureInPictureMode) hideSystemBars()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!backgroundAudioEnabled && playerRef?.isPlaying == true) {
            // Keep clean pause behavior when leaving unless user explicitly clicks PiP
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isInPip && !backgroundAudioEnabled) {
            playerRef?.pause()
        }
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        playerRef?.release()
        playerRef = null
        super.onDestroy()
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerScreen(
    player: ExoPlayer,
    title: String,
    isLocal: Boolean,
    isInPip: Boolean,
    seekIntervalSec: Int,
    accentColor: Color,
    onBack: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleOrientation: () -> Unit,
    onAdjustBrightness: (Float) -> Unit,
    getWindowBrightness: () -> Float,
    onDownloadRemote: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var isBuffering by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentPos by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var bufferedPos by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }

    var aspectMode by remember { mutableStateOf(AspectMode.FIT) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var subtitlesSheetOpen by remember { mutableStateOf(false) }
    var subtitleOptions by remember { mutableStateOf<List<SubtitleOption>>(emptyList()) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var selectedSubtitleIndex by remember { mutableIntStateOf(-1) }

    var verticalHud by remember { mutableStateOf(VerticalHudState()) }
    var doubleTapHud by remember { mutableStateOf(DoubleTapHudState()) }
    var scrubHud by remember { mutableStateOf(ScrubHudState()) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isSeekingSlider by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableFloatStateOf(0f) }

    var lastTapWasForward by remember { mutableStateOf<Boolean?>(null) }
    var accumulatedSeek by remember { mutableIntStateOf(0) }
    var dragStartBrightness by remember { mutableFloatStateOf(0.5f) }
    var dragStartVolume by remember { mutableFloatStateOf(0.5f) }
    var dragAccumulatedDelta by remember { mutableFloatStateOf(0f) }
    var scrubStartPos by remember { mutableLongStateOf(0L) }
    var scrubTargetPos by remember { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    duration = player.duration.coerceAtLeast(0L)
                    errorMessage = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                errorMessage = "Playback failed: ${error.errorCodeName}"
            }

            override fun onTracksChanged(tracks: Tracks) {
                val opts = mutableListOf<SubtitleOption>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    if (group.type == C.TRACK_TYPE_TEXT) {
                        for (tIdx in 0 until group.length) {
                            val fmt = group.getTrackFormat(tIdx)
                            val label = fmt.label ?: fmt.language?.uppercase() ?: "Track ${opts.size + 1}"
                            opts.add(SubtitleOption(label, gIdx, tIdx))
                        }
                    }
                }
                subtitleOptions = opts
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            if (!isSeekingSlider) {
                currentPos = player.currentPosition.coerceAtLeast(0L)
                bufferedPos = player.bufferedPosition.coerceAtLeast(0L)
                duration = player.duration.coerceAtLeast(0L)
            }
            delay(350L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, interactionTick, speedMenuOpen, subtitlesSheetOpen) {
        if (controlsVisible && isPlaying && !speedMenuOpen && !subtitlesSheetOpen) {
            delay(3200L)
            controlsVisible = false
        }
    }

    fun hideVerticalHudSoon() {
        scope.launch {
            delay(900L)
            verticalHud = verticalHud.copy(visible = false)
        }
    }

    fun triggerDoubleTapSeek(forward: Boolean) {
        val deltaSec = if (forward) seekIntervalSec else -seekIntervalSec
        val target = (player.currentPosition + deltaSec * 1000L)
            .coerceIn(0L, player.duration.coerceAtLeast(player.currentPosition + 10_000L))
        player.seekTo(target)
        currentPos = target
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        if (lastTapWasForward == forward && doubleTapHud.visible) {
            accumulatedSeek += seekIntervalSec
        } else {
            accumulatedSeek = seekIntervalSec
            lastTapWasForward = forward
        }
        val tick = doubleTapHud.triggerCount + 1
        doubleTapHud = DoubleTapHudState(
            visible = true,
            isForward = forward,
            accumulatedSeconds = accumulatedSeek,
            triggerCount = tick
        )
        scope.launch {
            delay(750L)
            if (doubleTapHud.triggerCount == tick) {
                doubleTapHud = doubleTapHud.copy(visible = false)
                accumulatedSeek = 0
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
    ) {
        // Video Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    keepScreenOn = true
                    resizeMode = aspectMode.resizeMode
                }
            },
            update = { view ->
                view.resizeMode = aspectMode.resizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture Layer (disabled into lock-only tap when screen is locked)
        if (!isInPip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked, seekIntervalSec) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                                interactionTick++
                            },
                            onDoubleTap = { offset ->
                                if (isLocked) return@detectTapGestures
                                val w = containerSize.width.toFloat().coerceAtLeast(1f)
                                if (offset.x < w * 0.45f) {
                                    triggerDoubleTapSeek(false)
                                } else if (offset.x > w * 0.55f) {
                                    triggerDoubleTapSeek(true)
                                } else {
                                    if (player.isPlaying) player.pause() else player.play()
                                }
                            }
                        )
                    }
                    .then(
                        if (!isLocked) {
                            Modifier
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { start ->
                                            dragAccumulatedDelta = 0f
                                            val w = containerSize.width.toFloat().coerceAtLeast(1f)
                                            if (start.x < w * 0.5f) {
                                                dragStartBrightness = getWindowBrightness()
                                                verticalHud = VerticalHudState(true, HudAdjustType.BRIGHTNESS, dragStartBrightness)
                                            } else {
                                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                dragStartVolume = curVol.toFloat() / maxVolume.toFloat()
                                                verticalHud = VerticalHudState(true, HudAdjustType.VOLUME, dragStartVolume)
                                            }
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            val h = containerSize.height.toFloat().coerceAtLeast(400f)
                                            dragAccumulatedDelta += (-dragAmount) / (h * 0.65f)
                                            if (verticalHud.type == HudAdjustType.BRIGHTNESS) {
                                                val next = (dragStartBrightness + dragAccumulatedDelta).coerceIn(0.01f, 1f)
                                                onAdjustBrightness(next)
                                                verticalHud = VerticalHudState(true, HudAdjustType.BRIGHTNESS, next)
                                            } else {
                                                val next = (dragStartVolume + dragAccumulatedDelta).coerceIn(0f, 1f)
                                                val targetVol = (next * maxVolume).toInt().coerceIn(0, maxVolume)
                                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                                verticalHud = VerticalHudState(true, HudAdjustType.VOLUME, next)
                                            }
                                        },
                                        onDragEnd = { hideVerticalHudSoon() },
                                        onDragCancel = { hideVerticalHudSoon() }
                                    )
                                }
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            scrubStartPos = player.currentPosition
                                            scrubTargetPos = scrubStartPos
                                            dragAccumulatedDelta = 0f
                                            scrubHud = ScrubHudState(true, 0L, scrubStartPos, duration)
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            val w = containerSize.width.toFloat().coerceAtLeast(400f)
                                            dragAccumulatedDelta += dragAmount
                                            val maxScrubMs = minOf(duration.coerceAtLeast(60_000L), 180_000L)
                                            val deltaMs = ((dragAccumulatedDelta / w) * maxScrubMs).toLong()
                                            scrubTargetPos = (scrubStartPos + deltaMs)
                                                .coerceIn(0L, duration.coerceAtLeast(0L))
                                            scrubHud = ScrubHudState(
                                                visible = true,
                                                deltaMs = scrubTargetPos - scrubStartPos,
                                                targetMs = scrubTargetPos,
                                                durationMs = duration
                                            )
                                        },
                                        onDragEnd = {
                                            player.seekTo(scrubTargetPos)
                                            currentPos = scrubTargetPos
                                            scrubHud = scrubHud.copy(visible = false)
                                        },
                                        onDragCancel = { scrubHud = scrubHud.copy(visible = false) }
                                    )
                                }
                        } else Modifier
                    )
            )
        }

        // HUD Overlays
        if (!isInPip) {
            DoubleTapRippleHud(state = doubleTapHud, accentColor = accentColor)

            VerticalAdjustHud(
                state = verticalHud,
                accentColor = accentColor,
                modifier = Modifier
                    .align(
                        if (verticalHud.type == HudAdjustType.BRIGHTNESS) Alignment.CenterEnd
                        else Alignment.CenterStart
                    )
                    .padding(horizontal = 32.dp)
            )

            ScrubPreviewHud(
                state = scrubHud,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 84.dp)
            )
        }

        // Buffering or Error indicator
        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                color = accentColor,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(52.dp)
            )
        }
        errorMessage?.let { msg ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xDD111827))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(msg, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Retry",
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            errorMessage = null
                            player.prepare()
                            player.play()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Locked Screen subtle unlock button
        if (isLocked && !isInPip) {
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xCC0B101B))
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        .clickable {
                            isLocked = false
                            controlsVisible = true
                            interactionTick++
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = accentColor, modifier = Modifier.size(20.dp))
                    Text("Tap to Unlock", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Unlocked Full Controls
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Gradient & Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent))
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .basicMarquee()
                            .padding(end = 8.dp)
                    )
                    if (subtitleOptions.isNotEmpty()) {
                        IconButton(onClick = { subtitlesSheetOpen = true }) {
                            Icon(
                                if (subtitlesEnabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff,
                                contentDescription = "Subtitles",
                                tint = if (subtitlesEnabled) accentColor else Color.White
                            )
                        }
                    }
                    if (!isLocal) {
                        IconButton(onClick = {
                            onDownloadRemote()
                            interactionTick++
                        }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Download to Vault", tint = accentColor)
                        }
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color.White)
                    }
                }

                // Center Play / Seek Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(36.dp)
                ) {
                    IconButton(
                        onClick = {
                            triggerDoubleTapSeek(false)
                            interactionTick++
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Rewind", tint = Color.White, modifier = Modifier.size(30.dp))
                    }

                    IconButton(
                        onClick = {
                            if (player.isPlaying) player.pause() else player.play()
                            interactionTick++
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.92f))
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color(0xFF04070D),
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            triggerDoubleTapSeek(true)
                            interactionTick++
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }

                // Bottom Gradient & Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000)))
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = FormatUtils.formatDuration(
                                if (isSeekingSlider) (sliderValue * duration).toLong() else currentPos
                            ),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(10.dp))
                        val displayProgress = if (duration > 0L) {
                            if (isSeekingSlider) sliderValue else (currentPos.toFloat() / duration).coerceIn(0f, 1f)
                        } else 0f
                        Slider(
                            value = displayProgress,
                            onValueChange = {
                                isSeekingSlider = true
                                sliderValue = it
                                interactionTick++
                            },
                            onValueChangeFinished = {
                                val target = (sliderValue * duration).toLong()
                                player.seekTo(target)
                                currentPos = target
                                isSeekingSlider = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = FormatUtils.formatDuration(duration),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Lock Screen
                        ControlPillButton(
                            icon = Icons.Rounded.LockOpen,
                            label = "Lock",
                            onClick = {
                                isLocked = true
                                controlsVisible = true
                                interactionTick++
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        )

                        // Speed Picker
                        Box {
                            ControlPillButton(
                                icon = Icons.Rounded.Speed,
                                label = "${playbackSpeed}x",
                                onClick = {
                                    speedMenuOpen = true
                                    interactionTick++
                                }
                            )
                            DropdownMenu(
                                expanded = speedMenuOpen,
                                onDismissRequest = { speedMenuOpen = false },
                                modifier = Modifier.background(Color(0xFF141B29))
                            ) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${spd}x",
                                                color = if (spd == playbackSpeed) accentColor else Color.White,
                                                fontWeight = if (spd == playbackSpeed) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            playbackSpeed = spd
                                            player.setPlaybackSpeed(spd)
                                            speedMenuOpen = false
                                            interactionTick++
                                        }
                                    )
                                }
                            }
                        }

                        // Aspect Ratio Cycle
                        ControlPillButton(
                            icon = Icons.Rounded.AspectRatio,
                            label = aspectMode.label,
                            onClick = {
                                val next = AspectMode.entries[(aspectMode.ordinal + 1) % AspectMode.entries.size]
                                aspectMode = next
                                interactionTick++
                            }
                        )

                        // Manual Orientation Toggle (works even with system Auto-Rotate OFF)
                        ControlPillButton(
                            icon = Icons.Rounded.ScreenRotation,
                            label = "Rotate",
                            accent = accentColor,
                            onClick = {
                                onToggleOrientation()
                                interactionTick++
                            }
                        )
                    }
                }
            }
        }
    }

    if (subtitlesSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { subtitlesSheetOpen = false },
            containerColor = Color(0xFF121826),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    "Subtitles",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            subtitlesEnabled = false
                            selectedSubtitleIndex = -1
                            player.trackSelectionParameters = player.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .build()
                            subtitlesSheetOpen = false
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Off",
                        color = if (!subtitlesEnabled) accentColor else Color.White,
                        fontWeight = if (!subtitlesEnabled) FontWeight.Bold else FontWeight.Normal
                    )
                }
                subtitleOptions.forEachIndexed { idx, opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                subtitlesEnabled = true
                                selectedSubtitleIndex = idx
                                val group = player.currentTracks.groups.getOrNull(opt.groupIndex)
                                if (group != null) {
                                    player.trackSelectionParameters = player.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(
                                            TrackSelectionOverride(group.mediaTrackGroup, opt.trackIndex)
                                        )
                                        .build()
                                }
                                subtitlesSheetOpen = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            opt.label,
                            color = if (subtitlesEnabled && selectedSubtitleIndex == idx) accentColor else Color.White,
                            fontWeight = if (subtitlesEnabled && selectedSubtitleIndex == idx) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ControlPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
