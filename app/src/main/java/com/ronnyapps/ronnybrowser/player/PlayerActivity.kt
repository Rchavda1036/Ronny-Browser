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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.ronnyapps.ronnybrowser.data.local.VideoMarkerEntity
import com.ronnyapps.ronnybrowser.data.repository.BrowserSettings
import com.ronnyapps.ronnybrowser.media.DetectedMedia
import com.ronnyapps.ronnybrowser.media.MediaHttpClient
import com.ronnyapps.ronnybrowser.media.MediaKind
import com.ronnyapps.ronnybrowser.media.MediaSniffer
import com.ronnyapps.ronnybrowser.ui.components.RonnyBrandBadge
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import com.ronnyapps.ronnybrowser.ui.theme.contrastInkFor
import com.ronnyapps.ronnybrowser.ui.theme.rememberRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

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
private val PlayerSheetScrim = Color(0x73000000)

@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    private var playerRef: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var videoAspectRatio: Float = 16f / 9f
    private var isInPip by mutableStateOf(false)
    private var isRecentsPrivacyActive by mutableStateOf(false)
    private var backgroundAudioEnabled = true
    private var hideRecentsSetting = true

    private var sourceUrl: String = ""
    private var videoTitle: String = "Video"
    private var headersJson: String = "{}"
    private var pageUrl: String = ""
    private var videoIdKey: String = ""
    private var isLocalFile: Boolean = false
    private var isHlsHint: Boolean = false

    companion object {
        const val EXTRA_URL = "extra_url"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_HEADERS_JSON = "extra_headers_json"
        const val EXTRA_PAGE_URL = "extra_page_url"
        const val EXTRA_IS_LOCAL = "extra_is_local"
        const val EXTRA_IS_HLS = "extra_is_hls"
        const val EXTRA_VIDEO_ID = "extra_video_id"
        const val EXTRA_START_POS_MS = "extra_start_pos_ms"

        @Volatile
        var onPositionSync: ((sourceUrl: String, pageUrl: String, positionMs: Long) -> Unit)? = null

        fun launch(
            context: Context,
            url: String,
            title: String,
            headers: Map<String, String> = emptyMap(),
            pageUrl: String = "",
            isLocal: Boolean = false,
            isHls: Boolean = false,
            videoId: String = "",
            startPositionMs: Long = 0L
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
                putExtra(EXTRA_VIDEO_ID, videoId)
                putExtra(EXTRA_START_POS_MS, startPositionMs.coerceAtLeast(0L))
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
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
        isLocalFile = intent.getBooleanExtra(EXTRA_IS_LOCAL, false) ||
            sourceUrl.startsWith("file://") ||
            sourceUrl.startsWith("content://")
        isHlsHint = intent.getBooleanExtra(EXTRA_IS_HLS, false) || sourceUrl.lowercase().contains(".m3u8")
        val startPositionMs = intent.getLongExtra(EXTRA_START_POS_MS, 0L)
        videoIdKey = intent.getStringExtra(EXTRA_VIDEO_ID).orEmpty()
            .ifBlank { "url_${sourceUrl.hashCode()}" }

        if (sourceUrl.isBlank()) {
            Toast.makeText(this, "Invalid video URL", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val app = application as RonnyBrowserApp
        val headers = DetectedMedia.headersFromJson(headersJson)
        val isDownloadBlocked = MediaSniffer.isDownloadBlockedUrl(pageUrl) ||
            MediaSniffer.isDownloadBlockedUrl(sourceUrl)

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
        player.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = true

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsState(initial = BrowserSettings())
            val allDownloads by app.downloadEngine.allDownloads.collectAsState()
            val markerDao = remember { app.database.videoMarkerDao() }
            val markers by markerDao.observeForVideo(videoIdKey).collectAsState(initial = emptyList())
            val scope = rememberCoroutineScope()
            backgroundAudioEnabled = settings.backgroundAudioPlayback
            hideRecentsSetting = settings.hideRecentsContent
            val accentColor = Color(settings.accentPreset.darkPrimaryHex)
            val haptics = rememberRonnyHaptics(enabled = settings.tactileHapticsEnabled)

            val matchingDl = remember(allDownloads, sourceUrl) {
                if (isLocalFile || isDownloadBlocked) null
                else allDownloads.firstOrNull { it.sourceUrl == sourceUrl }
            }

            CompositionLocalProvider(LocalRonnyHaptics provides haptics) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PlayerScreen(
                        player = player,
                        title = videoTitle,
                        isLocal = isLocalFile,
                        isDownloadBlocked = isDownloadBlocked,
                        isInPip = isInPip,
                        seekIntervalSec = settings.seekIntervalSeconds,
                        backgroundAudioOn = settings.backgroundAudioPlayback,
                        accentColor = accentColor,
                        downloadStatus = matchingDl?.downloadStatus,
                        downloadProgress = matchingDl?.progress ?: 0f,
                        markers = markers,
                        onSaveMarker = { markerId, timestampMs, note ->
                            scope.launch(Dispatchers.IO) {
                                if (markerId == 0L) {
                                    markerDao.insert(
                                        VideoMarkerEntity(
                                            videoId = videoIdKey,
                                            timestampMs = timestampMs,
                                            noteText = note.trim()
                                        )
                                    )
                                } else {
                                    val existing = markers.firstOrNull { it.id == markerId }
                                    if (existing != null) {
                                        markerDao.update(existing.copy(noteText = note.trim()))
                                    }
                                }
                            }
                        },
                        onDeleteMarker = { marker ->
                            scope.launch(Dispatchers.IO) {
                                markerDao.delete(marker)
                            }
                        },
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
                            if (isDownloadBlocked) return@PlayerScreen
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
                                com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController.show(
                                    message = "Saving to Vault • ${settings.downloadThreadCount} Threads",
                                    icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Download,
                                    tone = com.ronnyapps.ronnybrowser.ui.components.StatusPillTone.ACCENT
                                )
                            } else if (matchingDl.downloadStatus == DownloadStatus.COMPLETED) {
                                com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController.show(
                                    message = "Already saved in Private Vault",
                                    icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.CheckCircle,
                                    tone = com.ronnyapps.ronnybrowser.ui.components.StatusPillTone.SUCCESS
                                )
                            } else {
                                com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController.show(
                                    message = "Download already in progress",
                                    icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Info,
                                    tone = com.ronnyapps.ronnybrowser.ui.components.StatusPillTone.ACCENT
                                )
                            }
                        }
                    )

                    if (!isInPip) {
                        com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillHost(
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }

                    // Ronny Logo Recents cover shown ONLY on user leave / true ON_STOP
                    // (never on ON_PAUSE, notification shade, or PiP)
                    if (isRecentsPrivacyActive && settings.hideRecentsContent && !isInPip) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1000f)
                                .background(Color(settings.themeId.backgroundHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            RonnyBrandBadge(size = 132.dp)
                        }
                    }
                }
            }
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
            isRecentsPrivacyActive = false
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
            isRecentsPrivacyActive = false
        } else {
            hideSystemBars()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isInPip && hideRecentsSetting) {
            isRecentsPrivacyActive = true
        }
    }

    override fun onStart() {
        super.onStart()
        isRecentsPrivacyActive = false
    }

    override fun onResume() {
        super.onResume()
        isRecentsPrivacyActive = false
    }

    override fun onStop() {
        super.onStop()
        if (!isInPip && !backgroundAudioEnabled) {
            playerRef?.pause()
        }
        if (!isInPip && hideRecentsSetting) {
            isRecentsPrivacyActive = true
        }
    }

    override fun onDestroy() {
        val pos = playerRef?.currentPosition ?: 0L
        if (!isLocalFile && pos > 0L) {
            onPositionSync?.invoke(sourceUrl, pageUrl, pos)
        }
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
    isDownloadBlocked: Boolean,
    isInPip: Boolean,
    seekIntervalSec: Int,
    backgroundAudioOn: Boolean,
    accentColor: Color,
    downloadStatus: DownloadStatus?,
    downloadProgress: Float,
    markers: List<VideoMarkerEntity>,
    onSaveMarker: (id: Long, timestampMs: Long, note: String) -> Unit,
    onDeleteMarker: (VideoMarkerEntity) -> Unit,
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

    // Video Timestamp Markers & Notes state
    var markerDialogOpen by remember { mutableStateOf(false) }
    var editingMarkerId by remember { mutableLongStateOf(0L) }
    var editingMarkerTimeMs by remember { mutableLongStateOf(0L) }
    var editingMarkerNote by remember { mutableStateOf("") }
    var notesSheetOpen by remember { mutableStateOf(false) }
    var activeTooltipMarker by remember { mutableStateOf<VideoMarkerEntity?>(null) }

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

    LaunchedEffect(
        controlsVisible,
        isPlaying,
        interactionTick,
        speedMenuOpen,
        subtitlesSheetOpen,
        notesSheetOpen,
        markerDialogOpen,
        activeTooltipMarker
    ) {
        if (controlsVisible && isPlaying && !speedMenuOpen && !subtitlesSheetOpen &&
            !notesSheetOpen && !markerDialogOpen && activeTooltipMarker == null
        ) {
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
                    Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Lock, "Unlock", tint = accentColor, modifier = Modifier.size(18.dp))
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
                // Top Bar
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
                        Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.ArrowLeft, "Back", tint = PlayerScrimInk, modifier = Modifier.size(22.dp))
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
                    // Timestamp Notes List Button: Notes (count)
                    Row(
                        modifier = Modifier
                            .ronnyPressScale()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (markers.isNotEmpty()) accentColor.copy(alpha = 0.22f) else PlayerScrimInk.copy(alpha = 0.12f))
                            .border(
                                width = 1.dp,
                                color = if (markers.isNotEmpty()) accentColor.copy(alpha = 0.55f) else Color.Transparent,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                haptics.tap()
                                notesSheetOpen = true
                                interactionTick++
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Bookmark,
                            "Timestamp Notes",
                            tint = if (markers.isNotEmpty()) accentColor else PlayerScrimInk,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            "Notes (${markers.size})",
                            color = PlayerScrimInk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
                        com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController.show(
                            message = if (!backgroundAudioOn) "Background audio enabled" else "Background audio paused on leave",
                            icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Headphones,
                            tone = com.ronnyapps.ronnybrowser.ui.components.StatusPillTone.ACCENT
                        )
                        interactionTick++
                    }) {
                        Icon(
                            com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Headphones,
                            "Background Audio",
                            tint = if (backgroundAudioOn) accentColor else PlayerScrimInk.copy(alpha = 0.55f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (!isLocal && !isDownloadBlocked) {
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
                                Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.CheckCircle, "Saved in Vault", tint = Color(0xFF34D399), modifier = Modifier.size(21.dp))
                            }
                            else -> IconButton(onClick = { onDownloadRemote(); interactionTick++ }) {
                                Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Download, "Download to Vault", tint = accentColor, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                    IconButton(onClick = { haptics.tap(); onEnterPip() }) {
                        Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.PictureInPicture, "Picture-in-Picture", tint = PlayerScrimInk, modifier = Modifier.size(21.dp))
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
                        Icon(Icons.Rounded.Replay10, "Rewind", tint = PlayerScrimInk, modifier = Modifier.size(if (isTablet) 34.dp else 28.dp))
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
                            if (isPlaying) com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Pause else com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Play,
                            if (isPlaying) "Pause" else "Play",
                            tint = onAccent,
                            modifier = Modifier.size(if (isTablet) 42.dp else 34.dp)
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
                        Icon(Icons.Rounded.Forward10, "Forward", tint = PlayerScrimInk, modifier = Modifier.size(if (isTablet) 34.dp else 28.dp))
                    }
                }

                // Bottom Bar with Marker Dots + Hold-to-Read Floating Tooltip Bubble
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

                        MarkedTimelineSlider(
                            progress = displayProgress,
                            durationMs = duration,
                            markers = markers,
                            accentColor = accentColor,
                            activeTooltipMarker = activeTooltipMarker,
                            onActiveTooltipChange = { m ->
                                if (m != null && m.id != activeTooltipMarker?.id) {
                                    haptics.tick()
                                }
                                activeTooltipMarker = m
                            },
                            onScrubChange = { frac ->
                                isSeekingSlider = true
                                sliderValue = frac
                                interactionTick++
                                if (duration > 0L) {
                                    val scrubMs = (frac * duration).toLong()
                                    val near = markers.minByOrNull { abs(it.timestampMs - scrubMs) }
                                        ?.takeIf { abs(it.timestampMs - scrubMs) <= (duration * 0.025f).toLong().coerceAtLeast(1500L) }
                                    if (near != null && near.id != activeTooltipMarker?.id) {
                                        haptics.tick()
                                    }
                                    activeTooltipMarker = near
                                }
                            },
                            onScrubFinished = {
                                haptics.tick()
                                val target = (sliderValue * duration).toLong()
                                player.seekTo(target)
                                currentPos = target
                                isSeekingSlider = false
                                activeTooltipMarker = null
                            },
                            onJumpToMarker = { m ->
                                haptics.tick()
                                player.seekTo(m.timestampMs)
                                currentPos = m.timestampMs
                                interactionTick++
                            },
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
                        ControlPillButton(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Unlock, "Lock") {
                            haptics.tap()
                            isLocked = true
                            controlsVisible = true
                            interactionTick++
                        }
                        // Pin / Add Timestamp Marker (+) button
                        ControlPillButton(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.BookmarkPlus, "Pin", accent = accentColor) {
                            haptics.tap()
                            editingMarkerId = 0L
                            editingMarkerTimeMs = player.currentPosition.coerceAtLeast(0L)
                            editingMarkerNote = ""
                            player.pause()
                            markerDialogOpen = true
                            interactionTick++
                        }
                        Box {
                            ControlPillButton(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Gauge, "${playbackSpeed}x") {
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
                        ControlPillButton(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Maximize, aspectMode.label) {
                            haptics.tick()
                            aspectMode = AspectMode.entries[(aspectMode.ordinal + 1) % AspectMode.entries.size]
                            interactionTick++
                        }
                        ControlPillButton(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.RotateCw, "Rotate", accent = accentColor) {
                            haptics.tap()
                            onToggleOrientation()
                            interactionTick++
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Timestamp Marker Dialog
    if (markerDialogOpen) {
        AlertDialog(
            onDismissRequest = { markerDialogOpen = false },
            containerColor = Color(0xFF141822),
            titleContentColor = PlayerScrimInk,
            textContentColor = PlayerScrimInk,
            title = {
                Text(
                    if (editingMarkerId == 0L) "Pin Moment • ${FormatUtils.formatDuration(editingMarkerTimeMs)}"
                    else "Edit Note • ${FormatUtils.formatDuration(editingMarkerTimeMs)}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = editingMarkerNote,
                    onValueChange = { editingMarkerNote = it },
                    placeholder = { Text("e.g., Key formula explanation", color = PlayerScrimInk.copy(alpha = 0.45f)) },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = PlayerScrimInk.copy(alpha = 0.28f),
                        focusedTextColor = PlayerScrimInk,
                        unfocusedTextColor = PlayerScrimInk,
                        cursorColor = accentColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = { markerDialogOpen = false }) {
                    Text("Cancel", color = PlayerScrimInk.copy(alpha = 0.72f))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editingMarkerNote.isNotBlank(),
                    onClick = {
                        haptics.confirm()
                        onSaveMarker(editingMarkerId, editingMarkerTimeMs, editingMarkerNote)
                        markerDialogOpen = false
                        com.ronnyapps.ronnybrowser.ui.components.RonnyStatusPillController.show(
                            message = "Note pinned at ${FormatUtils.formatDuration(editingMarkerTimeMs)}",
                            icon = com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.BookmarkPlus,
                            tone = com.ronnyapps.ronnybrowser.ui.components.StatusPillTone.SUCCESS
                        )
                    }
                ) {
                    Text("Save", color = accentColor, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Timestamp Notes List Bottom Sheet (Translucent scrim)
    if (notesSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { notesSheetOpen = false },
            sheetMaxWidth = 480.dp,
            scrimColor = PlayerSheetScrim,
            containerColor = Color(0xFF12141C),
            contentColor = PlayerScrimInk
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Timestamp Notes (${markers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PlayerScrimInk
                    )
                    TextButton(
                        onClick = {
                            haptics.tap()
                            notesSheetOpen = false
                            editingMarkerId = 0L
                            editingMarkerTimeMs = player.currentPosition.coerceAtLeast(0L)
                            editingMarkerNote = ""
                            player.pause()
                            markerDialogOpen = true
                        }
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, null, tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pin Now", color = accentColor, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (markers.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No notes pinned yet. Tap \"Pin\" during playback to bookmark key moments.",
                            color = PlayerScrimInk.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(markers, key = { it.id }) { m ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .ronnyPressScale(0.97f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1B1F2B))
                                    .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.tick()
                                        player.seekTo(m.timestampMs)
                                        currentPos = m.timestampMs
                                        notesSheetOpen = false
                                    }
                                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    FormatUtils.formatDuration(m.timestampMs),
                                    color = accentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accentColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    m.noteText,
                                    color = PlayerScrimInk,
                                    fontSize = 13.5.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        notesSheetOpen = false
                                        editingMarkerId = m.id
                                        editingMarkerTimeMs = m.timestampMs
                                        editingMarkerNote = m.noteText
                                        markerDialogOpen = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, "Edit Note", tint = PlayerScrimInk.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        onDeleteMarker(m)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, "Delete Note", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (subtitlesSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { subtitlesSheetOpen = false },
            sheetMaxWidth = 480.dp,
            scrimColor = PlayerSheetScrim,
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

/**
 * Custom progress bar hosting Slider + crisp saved marker pips + hold-to-read floating tooltip bubble.
 */
@Composable
private fun MarkedTimelineSlider(
    progress: Float,
    durationMs: Long,
    markers: List<VideoMarkerEntity>,
    accentColor: Color,
    activeTooltipMarker: VideoMarkerEntity?,
    onActiveTooltipChange: (VideoMarkerEntity?) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    onJumpToMarker: (VideoMarkerEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val horizontalPadPx = remember(density) { with(density) { 10.dp.toPx() } }

    Box(modifier = modifier) {
        // Floating Tooltip Bubble directly above the hovered / held marker dot
        activeTooltipMarker?.let { marker ->
            if (durationMs > 0L) {
                val frac = (marker.timestampMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val usableW = (trackWidthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
                val dotX = horizontalPadPx + frac * usableW
                var bubbleWidthPx by remember { mutableFloatStateOf(180f) }
                val clampedX = (dotX - bubbleWidthPx / 2f)
                    .coerceIn(0f, (trackWidthPx - bubbleWidthPx).coerceAtLeast(0f))

                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .graphicsLayer {
                            translationX = clampedX
                            translationY = with(density) { (-54).dp.toPx() }
                        }
                        .onSizeChanged { bubbleWidthPx = it.width.toFloat() }
                        .widthIn(max = 260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xEE111520))
                        .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        FormatUtils.formatDuration(marker.timestampMs),
                        color = accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        marker.noteText,
                        color = PlayerScrimInk,
                        fontSize = 12.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(markers, durationMs) {
                    if (markers.isEmpty() || durationMs <= 0L) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val usableW = (trackWidthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
                        val hitRadiusPx = with(density) { 18.dp.toPx() }
                        val nearest = markers.minByOrNull { m ->
                            val dotX = horizontalPadPx + (m.timestampMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * usableW
                            abs(dotX - down.position.x)
                        }
                        val hitDist = nearest?.let { m ->
                            val dotX = horizontalPadPx + (m.timestampMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * usableW
                            abs(dotX - down.position.x)
                        } ?: Float.MAX_VALUE

                        if (nearest != null && hitDist <= hitRadiusPx) {
                            onActiveTooltipChange(nearest)
                            val startTime = System.currentTimeMillis()
                            var lastUp = false
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val active = event.changes.firstOrNull { it.pressed }
                                if (active == null) {
                                    lastUp = true
                                    break
                                }
                                // Keep tooltip live as finger slides across nearby marker dots
                                val over = markers.minByOrNull { m ->
                                    val dotX = horizontalPadPx + (m.timestampMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * usableW
                                    abs(dotX - active.position.x)
                                }
                                val overDist = over?.let { m ->
                                    val dotX = horizontalPadPx + (m.timestampMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * usableW
                                    abs(dotX - active.position.x)
                                } ?: Float.MAX_VALUE
                                if (over != null && overDist <= hitRadiusPx * 1.4f) {
                                    onActiveTooltipChange(over)
                                } else {
                                    onActiveTooltipChange(null)
                                }
                            }
                            if (lastUp) {
                                val heldMs = System.currentTimeMillis() - startTime
                                if (heldMs < 260L) {
                                    onJumpToMarker(nearest)
                                }
                                onActiveTooltipChange(null)
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Slider(
                value = progress,
                enabled = durationMs > 0L,
                onValueChange = onScrubChange,
                onValueChangeFinished = onScrubFinished,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = PlayerScrimInk.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Crisp marker dots/pips drawn directly along the Slider track
            if (durationMs > 0L && markers.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                ) {
                    val usableW = (size.width - horizontalPadPx * 2f).coerceAtLeast(1f)
                    val cy = size.height / 2f
                    markers.forEach { m ->
                        val frac = (m.timestampMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        val cx = horizontalPadPx + frac * usableW
                        val isActive = activeTooltipMarker?.id == m.id
                        drawCircle(
                            color = Color(0xFF0A0C12),
                            radius = if (isActive) 7.5.dp.toPx() else 5.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = if (isActive) Color(0xFFFDE047) else Color(0xFFFFFFFF),
                            radius = if (isActive) 5.5.dp.toPx() else 3.5.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                }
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
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, label, tint = accent, modifier = Modifier.size(17.dp))
        Text(label, color = PlayerScrimInk, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}
