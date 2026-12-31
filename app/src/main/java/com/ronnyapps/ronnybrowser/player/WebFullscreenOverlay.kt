package com.ronnyapps.ronnybrowser.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import com.ronnyapps.ronnybrowser.ui.theme.contrastInkFor
import com.ronnyapps.ronnybrowser.ui.theme.ronnyPressScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val OverlayScrimBg = Color(0xCC0A0C12)
private val OverlayScrimInk = Color(0xFFF8FAFC)

private enum class WebAspectMode(val label: String, val cssFit: String) {
    FIT("Fit", "contain"),
    FILL("Fill", "fill"),
    ZOOM("Zoom", "cover")
}

/**
 * Unified Aloha-style Fullscreen Web Video Player Overlay wrapping WebChromeClient.onShowCustomView.
 * Suppresses native HTML5 <video controls> via JS/CSS while active so ONLY ONE clean control set renders.
 */
@Composable
fun WebFullscreenOverlay(
    customView: View,
    title: String,
    seekIntervalSeconds: Int,
    accentColor: Color,
    hasDownloadableMedia: Boolean,
    isDownloadingCurrent: Boolean,
    isSavedCurrent: Boolean,
    onJsSeek: (Int) -> Unit,
    onJsSeekToMs: (Long) -> Unit,
    onTogglePlayPause: ((isPlaying: Boolean) -> Unit) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetObjectFit: (String) -> Unit,
    onQueryState: ((currentMs: Long, durationMs: Long, isPlaying: Boolean, playbackRate: Float) -> Unit) -> Unit,
    onOpenDownloadSheet: () -> Unit,
    onEnterPip: (() -> Unit)? = null,
    onExitFullscreen: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val haptics = LocalRonnyHaptics.current
    val scope = rememberCoroutineScope()
    val onAccent = remember(accentColor) { contrastInkFor(accentColor) }

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeekingSlider by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableFloatStateOf(0f) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(WebAspectMode.FIT) }

    var verticalHud by remember { mutableStateOf(VerticalHudState()) }
    var doubleTapHud by remember { mutableStateOf(DoubleTapHudState()) }
    var scrubHud by remember { mutableStateOf(ScrubHudState()) }
    var lastTapForward by remember { mutableStateOf<Boolean?>(null) }
    var accumSeek by remember { mutableIntStateOf(0) }

    DisposableEffect(activity) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.let { act ->
            val controller = WindowInsetsControllerCompat(act.window, act.window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            WindowCompat.setDecorFitsSystemWindows(act.window, false)
        }
        onDispose {
            activity?.let { act ->
                val controller = WindowInsetsControllerCompat(act.window, act.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = originalOrientation
            }
        }
    }

    // Poll HTML5 video playback state for unified seekbar & play/pause icon
    LaunchedEffect(Unit) {
        while (true) {
            if (!isSeekingSlider) {
                onQueryState { cur, dur, playing, rate ->
                    currentMs = cur
                    durationMs = dur
                    isPlaying = playing
                    playbackSpeed = rate
                }
            }
            delay(380L)
        }
    }

    // Auto-fade controls after 3.2s when playing
    LaunchedEffect(controlsVisible, isPlaying, interactionTick, speedMenuOpen) {
        if (controlsVisible && isPlaying && !speedMenuOpen) {
            delay(3200L)
            controlsVisible = false
        }
    }

    fun triggerSeek(forward: Boolean) {
        val delta = if (forward) seekIntervalSeconds else -seekIntervalSeconds
        onJsSeek(delta)
        currentMs = (currentMs + delta * 1000L).coerceIn(0L, if (durationMs > 0L) durationMs else Long.MAX_VALUE)
        haptics.tick()
        if (lastTapForward == forward && doubleTapHud.visible) {
            accumSeek += seekIntervalSeconds
        } else {
            accumSeek = seekIntervalSeconds
            lastTapForward = forward
        }
        val tick = doubleTapHud.triggerCount + 1
        doubleTapHud = DoubleTapHudState(true, forward, accumSeek, tick)
        scope.launch {
            delay(750L)
            if (doubleTapHud.triggerCount == tick) {
                doubleTapHud = doubleTapHud.copy(visible = false)
                accumSeek = 0
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val isTablet = maxWidth >= 600.dp

        AndroidView(
            factory = { ctx ->
                GestureInterceptFrameLayout(
                    context = ctx,
                    isLockedProvider = { isLocked },
                    onSingleTap = {
                        controlsVisible = !controlsVisible
                        interactionTick++
                    },
                    onDoubleTapSide = { forward -> triggerSeek(forward) },
                    onVerticalDragStart = { isLeft ->
                        val startLevel = if (isLeft) {
                            val b = activity?.window?.attributes?.screenBrightness ?: 0.5f
                            if (b in 0.01f..1f) b else 0.5f
                        } else {
                            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
                        }
                        verticalHud = VerticalHudState(
                            visible = true,
                            type = if (isLeft) HudAdjustType.BRIGHTNESS else HudAdjustType.VOLUME,
                            level = startLevel
                        )
                        startLevel
                    },
                    onVerticalDragUpdate = { isLeft, nextLevel ->
                        val clamped = nextLevel.coerceIn(0.01f, 1f)
                        if (isLeft) {
                            activity?.window?.let { win ->
                                val lp = win.attributes
                                lp.screenBrightness = clamped
                                win.attributes = lp
                            }
                            verticalHud = VerticalHudState(true, HudAdjustType.BRIGHTNESS, clamped)
                        } else {
                            val target = (nextLevel.coerceIn(0f, 1f) * maxVolume).toInt().coerceIn(0, maxVolume)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                            verticalHud = VerticalHudState(true, HudAdjustType.VOLUME, nextLevel.coerceIn(0f, 1f))
                        }
                    },
                    onVerticalDragEnd = {
                        scope.launch {
                            delay(850L)
                            verticalHud = verticalHud.copy(visible = false)
                        }
                    },
                    onHorizontalDragStart = {
                        onQueryState { cur, dur, playing, rate ->
                            currentMs = cur
                            durationMs = dur
                            isPlaying = playing
                            playbackSpeed = rate
                        }
                        scrubHud = ScrubHudState(true, 0L, currentMs, durationMs)
                    },
                    onHorizontalDragUpdate = { deltaMs ->
                        val target = (currentMs + deltaMs)
                            .coerceIn(0L, if (durationMs > 0L) durationMs else Long.MAX_VALUE)
                        scrubHud = ScrubHudState(true, deltaMs, target, durationMs)
                    },
                    onHorizontalDragEnd = { finalDeltaMs ->
                        val secDelta = (finalDeltaMs / 1000L).toInt()
                        if (secDelta != 0) onJsSeek(secDelta)
                        scrubHud = scrubHud.copy(visible = false)
                    }
                ).apply {
                    (customView.parent as? ViewGroup)?.removeView(customView)
                    addView(
                        customView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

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
                .padding(horizontal = if (isTablet) 48.dp else 28.dp)
        )

        ScrubPreviewHud(
            state = scrubHud,
            accentColor = accentColor,
            isTablet = isTablet,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = if (isTablet) 112.dp else 84.dp)
        )

        // Screen Locked Floating Unlock Chip
        if (isLocked) {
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
                        .background(OverlayScrimBg)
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
                    Text("Tap to Unlock", color = OverlayScrimInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Single Unified Aloha-Style Controls Overlay (Top bar + Center Play/Seek + Bottom bar)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(RonnyMotion.HudFade),
            exit = fadeOut(RonnyMotion.HudFade),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Bar: Back, Title, Download (non-blocklisted/non-DRM), PiP
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                        .statusBarsPadding()
                        .padding(horizontal = if (isTablet) 20.dp else 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { haptics.tap(); onExitFullscreen() }) {
                        Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.ArrowLeft, "Exit Fullscreen", tint = OverlayScrimInk, modifier = Modifier.size(22.dp))
                    }
                    Text(
                        text = title.ifBlank { "Video" },
                        color = OverlayScrimInk,
                        fontSize = if (isTablet) 18.sp else 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).basicMarquee().padding(end = 8.dp)
                    )
                    if (hasDownloadableMedia) {
                        when {
                            isDownloadingCurrent -> Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = accentColor,
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            isSavedCurrent -> IconButton(onClick = { haptics.tap(); onOpenDownloadSheet() }) {
                                Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.CheckCircle, "Saved in Vault", tint = Color(0xFF34D399), modifier = Modifier.size(21.dp))
                            }
                            else -> IconButton(onClick = { haptics.tap(); onOpenDownloadSheet() }) {
                                Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Download, "Download", tint = accentColor, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                    if (onEnterPip != null) {
                        IconButton(onClick = { haptics.tap(); onEnterPip() }) {
                            Icon(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.PictureInPicture, "Picture-in-Picture", tint = OverlayScrimInk, modifier = Modifier.size(21.dp))
                        }
                    }
                }

                // Center Rewind / Play-Pause / Forward
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 56.dp else 36.dp)
                ) {
                    IconButton(
                        onClick = { triggerSeek(false); interactionTick++ },
                        modifier = Modifier
                            .ronnyPressScale()
                            .size(if (isTablet) 68.dp else 56.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                    ) {
                        Icon(
                            Icons.Rounded.Replay10,
                            "Rewind",
                            tint = OverlayScrimInk,
                            modifier = Modifier.size(if (isTablet) 34.dp else 28.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onTogglePlayPause { playing -> isPlaying = playing }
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
                        onClick = { triggerSeek(true); interactionTick++ },
                        modifier = Modifier
                            .ronnyPressScale()
                            .size(if (isTablet) 68.dp else 56.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                    ) {
                        Icon(
                            Icons.Rounded.Forward10,
                            "Forward",
                            tint = OverlayScrimInk,
                            modifier = Modifier.size(if (isTablet) 34.dp else 28.dp)
                        )
                    }
                }

                // Bottom Bar: Seekbar + Lock, Speed, Aspect Ratio, Manual Orientation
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
                                if (isSeekingSlider) (sliderValue * durationMs).toLong() else currentMs
                            ),
                            color = OverlayScrimInk,
                            fontSize = if (isTablet) 13.5.sp else 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(12.dp))
                        val displayProgress = if (durationMs > 0L) {
                            if (isSeekingSlider) sliderValue else (currentMs.toFloat() / durationMs).coerceIn(0f, 1f)
                        } else 0f
                        Slider(
                            value = displayProgress,
                            enabled = durationMs > 0L,
                            onValueChange = {
                                isSeekingSlider = true
                                sliderValue = it
                                interactionTick++
                            },
                            onValueChangeFinished = {
                                haptics.tick()
                                val target = (sliderValue * durationMs).toLong()
                                onJsSeekToMs(target)
                                currentMs = target
                                isSeekingSlider = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = OverlayScrimInk.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            FormatUtils.formatDuration(durationMs),
                            color = OverlayScrimInk.copy(alpha = 0.8f),
                            fontSize = if (isTablet) 13.5.sp else 12.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WebControlPill(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Unlock, "Lock") {
                            haptics.tap()
                            isLocked = true
                            controlsVisible = true
                            interactionTick++
                        }
                        Box {
                            WebControlPill(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Gauge, "${playbackSpeed}x") {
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
                                                color = if (spd == playbackSpeed) accentColor else OverlayScrimInk,
                                                fontWeight = if (spd == playbackSpeed) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            haptics.tick()
                                            playbackSpeed = spd
                                            onSetPlaybackSpeed(spd)
                                            speedMenuOpen = false
                                            interactionTick++
                                        }
                                    )
                                }
                            }
                        }
                        WebControlPill(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.Maximize, aspectMode.label) {
                            haptics.tick()
                            val next = WebAspectMode.entries[(aspectMode.ordinal + 1) % WebAspectMode.entries.size]
                            aspectMode = next
                            onSetObjectFit(next.cssFit)
                            interactionTick++
                        }
                        WebControlPill(com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons.RotateCw, "Rotate", accent = accentColor) {
                            haptics.tap()
                            activity?.let { act ->
                                val cur = act.resources.configuration.orientation
                                act.requestedOrientation = if (cur == Configuration.ORIENTATION_LANDSCAPE) {
                                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                            }
                            interactionTick++
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebControlPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color = OverlayScrimInk,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .ronnyPressScale()
            .clip(RoundedCornerShape(18.dp))
            .background(OverlayScrimInk.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, label, tint = accent, modifier = Modifier.size(18.dp))
        Text(label, color = OverlayScrimInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

private class GestureInterceptFrameLayout(
    context: Context,
    private val isLockedProvider: () -> Boolean,
    private val onSingleTap: () -> Unit,
    private val onDoubleTapSide: (Boolean) -> Unit,
    private val onVerticalDragStart: (Boolean) -> Float,
    private val onVerticalDragUpdate: (Boolean, Float) -> Unit,
    private val onVerticalDragEnd: () -> Unit,
    private val onHorizontalDragStart: () -> Unit,
    private val onHorizontalDragUpdate: (Long) -> Unit,
    private val onHorizontalDragEnd: (Long) -> Unit
) : FrameLayout(context) {

    private var downX = 0f
    private var downY = 0f
    private var dragMode = 0 // 0=none, 1=vertical, 2=horizontal
    private var dragStartLevel = 0.5f
    private var dragIsLeft = false
    private var lastHorizontalDeltaMs = 0L
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                onSingleTap()
                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (isLockedProvider()) return true
                val w = width.toFloat().coerceAtLeast(1f)
                if (e.x < w * 0.45f) {
                    onDoubleTapSide(false)
                    return true
                } else if (e.x > w * 0.55f) {
                    onDoubleTapSide(true)
                    return true
                }
                return false
            }
        }
    )

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        // Intercept all gestures so Ronny's unified fullscreen overlay owns every tap/swipe cleanly
        if (isLockedProvider()) return true
        gestureDetector.onTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                dragMode = 0
                lastHorizontalDeltaMs = 0L
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - downX)
                val dy = abs(ev.y - downY)
                if (dy > touchSlop * 2 && dy > dx * 1.4f) {
                    dragMode = 1
                    dragIsLeft = downX < width * 0.5f
                    dragStartLevel = onVerticalDragStart(dragIsLeft)
                    return true
                } else if (dx > touchSlop * 2.5 && dx > dy * 1.6f) {
                    dragMode = 2
                    onHorizontalDragStart()
                    return true
                }
            }
        }
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isLockedProvider()) {
            gestureDetector.onTouchEvent(event)
            return true
        }
        gestureDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (dragMode == 0) {
                    val dx = abs(event.x - downX)
                    val dy = abs(event.y - downY)
                    if (dy > touchSlop * 2 && dy > dx * 1.4f) {
                        dragMode = 1
                        dragIsLeft = downX < width * 0.5f
                        dragStartLevel = onVerticalDragStart(dragIsLeft)
                    } else if (dx > touchSlop * 2.5 && dx > dy * 1.6f) {
                        dragMode = 2
                        onHorizontalDragStart()
                    }
                }
                if (dragMode == 1) {
                    val h = height.toFloat().coerceAtLeast(400f)
                    val delta = (downY - event.y) / (h * 0.65f)
                    onVerticalDragUpdate(dragIsLeft, dragStartLevel + delta)
                } else if (dragMode == 2) {
                    val w = width.toFloat().coerceAtLeast(400f)
                    val fraction = (event.x - downX) / w
                    lastHorizontalDeltaMs = (fraction * 120_000f).toLong()
                    onHorizontalDragUpdate(lastHorizontalDeltaMs)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragMode == 1) {
                    dragMode = 0
                    onVerticalDragEnd()
                } else if (dragMode == 2) {
                    dragMode = 0
                    onHorizontalDragEnd(lastHorizontalDeltaMs)
                }
            }
        }
        return true
    }
}
