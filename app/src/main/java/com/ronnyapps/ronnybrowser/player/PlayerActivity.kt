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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
import com.ronnyapps.ronnybrowser.data.local.DownloadStatus
import com.ronnyapps.ronnybrowser.data.repository.BrowserSettings
import com.ronnyapps.ronnybrowser.media.DetectedMedia
import com.ronnyapps.ronnybrowser.media.MediaHttpClient
import com.ronnyapps.ronnybrowser.media.MediaKind
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import com.ronnyapps.ronnybrowser.ui.theme.contrastInkFor
import com.ronnyapps.ronnybrowser.ui.theme.rememberRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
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

private val PlayerScrimInk = Color(0xFFF8FAFC)
private val PlayerScrimBg = Color(0xCC0A0C12)

@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    private var playerRef: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var videoAspectRatio: Float = 16f / 9f
    private var isInPip by mutableStateOf(false)
    private var showPrivacyCurtain by mutableStateOf(false)
    private var backgroundAudioEnabled = true
    private var hideRecentsSetting = true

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
        applyRecentsPrivacyFlags(true)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        sourceUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        videoTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Ronny Player" }
        headersJson = intent.getStringExtra(EXTRA_HEADERS_JSON).orEmpty()
        pageUrl = intent.getStringExtra(EXTRA_PAGE_URL).orEmpty()
        isLocalFile = intent.getBooleanExtra(EXTRA_IS_LOCAL, false) ||
            sourceUrl.startsWith("file://") ||
            sourceUrl.startsWith("content://")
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
            .setMediaMetadata(MediaMetadata.Builder().setTitle(videoTitle).build())
            .build()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsState(initial = BrowserSettings())
            val allDownloads by app.downloadEngine.allDownloads.collectAsState()
            val scope = rememberCoroutineScope()
            backgroundAudioEnabled = settings.backgroundAudioPlayback
            hideRecentsSetting = settings.hideRecentsContent
            val accentColor = Color(settings.accentPreset.darkPrimaryHex)
            val haptics = rememberRonnyHaptics(enabled = settings.tactileHapticsEnabled)

            SideEffect {
                applyRecentsPrivacyFlags(settings.hideRecentsContent)
            }

            DisposableEffect(lifecycle, settings.hideRecentsContent) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                            if (settings.hideRecentsContent && !isInPip) {
                                showPrivacyCurtain = true
                            }
                        }
                        Lifecycle.Event.ON_RESUME -> {
                            showPrivacyCurtain = false
                        }
                        else -> Unit
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            val matchingDl = remember(allDownloads, sourceUrl) {
                if (isLocalFile) null else allDownloads.firstOrNull { it.sourceUrl == sourceUrl }
            }

            CompositionLocalProvider(LocalRonnyHaptics provides haptics) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PlayerScreen(
                        player = player,
                        title = videoTitle,
                        isLocal = isLocalFile,
                        isInPip = isInPip,
                        seekIntervalSec = settings.seekIntervalSeconds,
                        backgroundAudioOn = settings.backgroundAudioPlayback,
                        accentColor = accentColor,
                        downloadStatus = matchingDl?.downloadStatus,
                        downloadProgress = matchingDl?.progress ?: 0f,
                        onBack = { finish() },
                        onEnterPip = { enterPip() },
                        onToggleBackgroundAudio = {
                            scope.launch {
                                app.settingsRepository.setBackgroundAudioPlayback(!settings.backgroundAudioPlayback)
                            }
                        },
                        onToggleOrientation = { toggleManualOrientation() },
                        onAdjustBrightness = { level -> setWindowBrightness(level) },
                        getWindowBrightness = { getWindowBrightness() },
                        onDownloadRemote = {
                            if (matchingDl == null || matchingDl.downloadStatus == DownloadStatus.FAILED) {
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
                                haptics.confirm()
                                Toast.makeText(this@PlayerActivity, "Downloading to Private Vault", Toast.LENGTH_SHORT).show()
                            } else if (matchingDl.downloadStatus == DownloadStatus.COMPLETED) {
                                Toast.makeText(this@PlayerActivity, "Already saved in Private Vault", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this@PlayerActivity, "Download already in progress", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    if (showPrivacyCurtain && settings.hideRecentsContent && !isInPip) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1000f)
                                .background(Color.Black)
                        )
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && hideRecentsSetting && !isInPip) {
            showPrivacyCurtain = true
        } else if (hasFocus) {
            showPrivacyCurtain = false
        }
    }

    private fun applyRecentsPrivacyFlags(hideInRecents: Boolean) {
        if (hideInRecents) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!hideInRecents)
        }
    }

    private fun buildPlayer(headers: Map<String, String>): ExoPlayer {
        val okHttpFactory = OkHttpDataSource.Factory(MediaHttpClient.client)
            .setUserAgent(
                headers["User-Agent"]
                    ?: "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
            )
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
            showPrivacyCurtain = false
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            showPrivacyCurtain = false
        } else {
            hideSystemBars()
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
    backgroundAudioOn: Boolean,
    accentColor: Color,
    downloadStatus: DownloadStatus?,
    downloadProgress: Float,
    onBack: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleBackgroundAudio: () -> Unit,
    onToggleOrientation: () -> Unit,
    onAdjustBrightness: (Float) -> Unit,
    getWindowBrightness: () -> Float,
    onDownloadRemote: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val haptics = LocalRonnyHaptics.current
    val scope = rememberCoroutineScope()
    val onAccent = remember(accentColor) { contrastInkFor(accentColor) }

    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var isBuffering by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentPos by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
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
    var lastScrubTickSec by remember { mutableLongStateOf(-1L) }

    var lastTapWasForward by remember { mutableStateOf<Boolean?>(null) }
    var accumulatedSeek by remember { mutableIntStateOf(0) }
    var dragStartBrightness by remember { mutableFloatStateOf(0.5f) }
    var dragStartVolume by remember { mutableFloatStateOf(0.5f) }
    var dragAccumulatedDelta by remember { mutableFloatStateOf(0f) }
    var scrubStartPos by remember { mutableLongStateOf(0L) }
    var scrubTargetPos by remember { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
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
        haptics.tick()

        if (lastTapWasForward == forward && doubleTapHud.visible) {
            accumulatedSeek += seekIntervalSec
        } else {
            accumulatedSeek = seekIntervalSec
            lastTapWasForward = forward
        }
        val tick = doubleTapHud.triggerCount + 1
        doubleTapHud = DoubleTapHudState(true, forward, accumulatedSeek, tick)
        scope.launch {
            delay(750L)
            if (doubleTapHud.triggerCount == tick) {
                doubleTapHud = doubleTapHud.copy(visible = false)
                accumulatedSeek = 0
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
    ) {
        val isTablet = maxWidth >= 600.dp

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    keepScreenOn = true
                    resizeMode = aspectMode.resizeMode
                }
            },
            update = { view -> view.resizeMode = aspectMode.resizeMode },
            modifier = Modifier.fillMaxSize()
        )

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
                                if (offset.x < w * 0.44f) triggerDoubleTapSeek(false)
                                else if (offset.x > w * 0.56f) triggerDoubleTapSeek(true)
                                else if (player.isPlaying) player.pause() else player.play()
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
                                            lastScrubTickSec = scrubStartPos / 5000L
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
                                            val bucket = scrubTargetPos / 5000L
                                            if (bucket != lastScrubTickSec) {
                                                lastScrubTickSec = bucket
                                                haptics.tick()
                                            }
                                            scrubHud = ScrubHudState(
                                                true,
                                                scrubTargetPos - scrubStartPos,
                                                scrubTargetPos,
                                                duration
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

        if (!isInPip) {
            DoubleTapRippleHud(state = doubleTapHud, accentColor = accentColor, isTablet = isTablet)
            VerticalAdjustHud(
                state = verticalHud,
                accentColor = accentColor,
                isTablet = isTablet,
                modifier = Modifier
                    .align(
                        if (verticalHud.type == HudAdjustType.BRIGHTNESS) Alignment.CenterEnd
                        else Alignment.CenterStart
                    )
                    .padding(horizontal = if (isTablet) 48.dp else 32.dp)
            )
            ScrubPreviewHud(
                state = scrubHud,
                accentColor = accentColor,
                isTablet = isTablet,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = if (isTablet) 112.dp else 84.dp)
            )
        }

        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                color = accentColor,
                strokeWidth = 3.dp,
                modifier = Modifier.align(Alignment.Center).size(if (isTablet) 62.dp else 52.dp)
            )
        }

        errorMessage?.let { msg ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PlayerScrimBg)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(msg, color = PlayerScrimInk, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Retry",
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptics.tap()
                            errorMessage = null
                            player.prepare()
                            player.play()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        if (isLocked && !isInPip) {
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(RonnyMotion.HudFade),
                exit = fadeOut(RonnyMotion.HudFade),
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .ronnyPressScale()
                        .clip(RoundedCornerShape(24.dp))
                        .background(PlayerScrimBg)
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        .clickable {
                            haptics.tap()
                            isLocked = false
                            controlsVisible = true
                            interactionTick++
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, "Unlock", tint = accentColor, modifier = Modifier.size(20.dp))
                    Text("Tap to Unlock", color = PlayerScrimInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isInPip,
            enter = fadeIn(RonnyMotion.HudFade),
            exit = fadeOut(RonnyMotion.HudFade),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                        .statusBarsPadding()
                        .padding(horizontal = if (isTablet) 20.dp else 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { haptics.tap(); onBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = PlayerScrimInk)
                    }
                    Text(
                        text = title,
                        color = PlayerScrimInk,
                        fontSize = if (isTablet) 18.sp else 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).basicMarquee().padding(end = 8.dp)
                    )
                    if (subtitleOptions.isNotEmpty()) {
                        IconButton(onClick = { haptics.tap(); subtitlesSheetOpen = true }) {
                            Icon(
                                if (subtitlesEnabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff,
                                "Subtitles",
                                tint = if (subtitlesEnabled) accentColor else PlayerScrimInk
                            )
                        }
                    }
                    IconButton(onClick = {
                        haptics.tap()
                        onToggleBackgroundAudio()
                        Toast.makeText(
                            context,
                            if (!backgroundAudioOn) "Background audio enabled" else "Background audio paused on leave",
                            Toast.LENGTH_SHORT
                        ).show()
                        interactionTick++
                    }) {
                        Icon(
                            Icons.Rounded.Headphones,
                            "Background Audio",
                            tint = if (backgroundAudioOn) accentColor else PlayerScrimInk.copy(alpha = 0.55f)
                        )
                    }
                    if (!isLocal) {
                        when (downloadStatus) {
                            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.MERGING -> {
                                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        progress = { downloadProgress.coerceIn(0.1f, 1f) },
                                        color = accentColor,
                                        strokeWidth = 2.4.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            DownloadStatus.COMPLETED -> IconButton(onClick = { haptics.tap(); onDownloadRemote() }) {
                                Icon(Icons.Rounded.CheckCircle, "Saved in Vault", tint = Color(0xFF34D399))
                            }
                            else -> IconButton(onClick = { onDownloadRemote(); interactionTick++ }) {
                                Icon(Icons.Rounded.Download, "Download to Vault", tint = accentColor)
                            }
                        }
                    }
                    IconButton(onClick = { haptics.tap(); onEnterPip() }) {
                        Icon(Icons.Rounded.PictureInPictureAlt, "Picture-in-Picture", tint = PlayerScrimInk)
                    }
                }

                // Center Play / Seek Controls (proportionally scaled on tablets)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 56.dp else 36.dp)
                ) {
                    IconButton(
                        onClick = { triggerDoubleTapSeek(false); interactionTick++ },
                        modifier = Modifier
                            .ronnyPressScale()
                            .size(if (isTablet) 68.dp else 56.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                    ) {
                        Icon(Icons.Rounded.Replay10, "Rewind", tint = PlayerScrimInk, modifier = Modifier.size(if (isTablet) 36.dp else 30.dp))
                    }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            if (player.isPlaying) player.pause() else player.play()
                            interactionTick++
                        },
                        modifier = Modifier
                            .ronnyPressScale(0.92f)
                            .size(if (isTablet) 88.dp else 74.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.94f))
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            if (isPlaying) "Pause" else "Play",
                            tint = onAccent,
                            modifier = Modifier.size(if (isTablet) 48.dp else 40.dp)
                        )
                    }
                    IconButton(
                        onClick = { triggerDoubleTapSeek(true); interactionTick++ },
                        modifier = Modifier
                            .ronnyPressScale()
                            .size(if (isTablet) 68.dp else 56.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                    ) {
                        Icon(Icons.Rounded.Forward10, "Forward", tint = PlayerScrimInk, modifier = Modifier.size(if (isTablet) 36.dp else 30.dp))
                    }
                }

                // Bottom Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000))))
                        .navigationBarsPadding()
                        .padding(horizontal = if (isTablet) 32.dp else 16.dp, vertical = 14.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            FormatUtils.formatDuration(
                                if (isSeekingSlider) (sliderValue * duration).toLong() else currentPos
                            ),
                            color = PlayerScrimInk,
                            fontSize = if (isTablet) 13.5.sp else 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(12.dp))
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
                                haptics.tick()
                                val target = (sliderValue * duration).toLong()
                                player.seekTo(target)
                                currentPos = target
                                isSeekingSlider = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = PlayerScrimInk.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            FormatUtils.formatDuration(duration),
                            color = PlayerScrimInk.copy(alpha = 0.8f),
                            fontSize = if (isTablet) 13.5.sp else 12.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ControlPillButton(Icons.Rounded.LockOpen, "Lock") {
                            haptics.tap()
                            isLocked = true
                            controlsVisible = true
                            interactionTick++
                        }
                        Box {
                            ControlPillButton(Icons.Rounded.Speed, "${playbackSpeed}x") {
                                haptics.tap()
                                speedMenuOpen = true
                                interactionTick++
                            }
                            DropdownMenu(
                                expanded = speedMenuOpen,
                                onDismissRequest = { speedMenuOpen = false },
                                modifier = Modifier.background(Color(0xFF141822))
                            ) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${spd}x",
                                                color = if (spd == playbackSpeed) accentColor else PlayerScrimInk,
                                                fontWeight = if (spd == playbackSpeed) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            haptics.tick()
                                            playbackSpeed = spd
                                            player.setPlaybackSpeed(spd)
                                            speedMenuOpen = false
                                            interactionTick++
                                        }
                                    )
                                }
                            }
                        }
                        ControlPillButton(Icons.Rounded.AspectRatio, aspectMode.label) {
                            haptics.tick()
                            aspectMode = AspectMode.entries[(aspectMode.ordinal + 1) % AspectMode.entries.size]
                            interactionTick++
                        }
                        ControlPillButton(Icons.Rounded.ScreenRotation, "Rotate", accent = accentColor) {
                            haptics.tap()
                            onToggleOrientation()
                            interactionTick++
                        }
                    }
                }
            }
        }
    }

    if (subtitlesSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { subtitlesSheetOpen = false },
            sheetMaxWidth = 480.dp,
            containerColor = Color(0xFF12141C),
            contentColor = PlayerScrimInk
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).navigationBarsPadding()
            ) {
                Text("Subtitles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PlayerScrimInk)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptics.tick()
                            subtitlesEnabled = false
                            selectedSubtitleIndex = -1
                            player.trackSelectionParameters = player.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .build()
                            subtitlesSheetOpen = false
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp)
                ) {
                    Text("Off", color = if (!subtitlesEnabled) accentColor else PlayerScrimInk)
                }
                subtitleOptions.forEachIndexed { idx, opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.tick()
                                subtitlesEnabled = true
                                selectedSubtitleIndex = idx
                                val group = player.currentTracks.groups.getOrNull(opt.groupIndex)
                                if (group != null) {
                                    player.trackSelectionParameters = player.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, opt.trackIndex))
                                        .build()
                                }
                                subtitlesSheetOpen = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Text(opt.label, color = if (subtitlesEnabled && selectedSubtitleIndex == idx) accentColor else PlayerScrimInk)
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
    accent: Color = PlayerScrimInk,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .ronnyPressScale()
            .clip(RoundedCornerShape(18.dp))
            .background(PlayerScrimInk.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, label, tint = accent, modifier = Modifier.size(18.dp))
        Text(label, color = PlayerScrimInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
