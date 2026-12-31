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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val OverlayScrimBg = Color(0xBD0A0C12)
private val OverlayScrimInk = Color(0xFFF8FAFC)

/**
 * Fullscreen HTML5 / blob MSE gesture overlay wrapping WebChromeClient.onShowCustomView.
 * Supports:
 * - Left vertical swipe: Brightness HUD
 * - Right vertical swipe: Volume HUD
 * - Double-tap Left/Right: JS seek (-10s/+10s) with animated ripple HUD
 * - Horizontal drag: Smooth JS timeline scrubbing with live preview timestamp
 * - Floating controls: Download (with live downloading/saved badge), Manual Rotate, Lock, Exit
 */
@Composable
fun WebFullscreenOverlay(
    customView: View,
    seekIntervalSeconds: Int,
    accentColor: Color,
    hasDownloadableMedia: Boolean,
    isDownloadingCurrent: Boolean,
    isSavedCurrent: Boolean,
    onJsSeek: (Int) -> Unit,
    onQueryProgress: ((currentMs: Long, durationMs: Long) -> Unit) -> Unit,
    onOpenDownloadSheet: () -> Unit,
    onExitFullscreen: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    var isLocked by remember { mutableStateOf(false) }
    var verticalHud by remember { mutableStateOf(VerticalHudState()) }
    var doubleTapHud by remember { mutableStateOf(DoubleTapHudState()) }
    var scrubHud by remember { mutableStateOf(ScrubHudState()) }
    var lastTapForward by remember { mutableStateOf<Boolean?>(null) }
    var accumSeek by remember { mutableIntStateOf(0) }
    var cachedCurrentMs by remember { mutableStateOf(0L) }
    var cachedDurationMs by remember { mutableStateOf(0L) }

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

    fun triggerSeek(forward: Boolean) {
        val delta = if (forward) seekIntervalSeconds else -seekIntervalSeconds
        onJsSeek(delta)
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
                        onQueryProgress { cur, dur ->
                            cachedCurrentMs = cur
                            cachedDurationMs = dur
                        }
                        scrubHud = ScrubHudState(true, 0L, cachedCurrentMs, cachedDurationMs)
                    },
                    onHorizontalDragUpdate = { deltaMs ->
                        val target = (cachedCurrentMs + deltaMs)
                            .coerceIn(0L, if (cachedDurationMs > 0L) cachedDurationMs else Long.MAX_VALUE)
                        scrubHud = ScrubHudState(true, deltaMs, target, cachedDurationMs)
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

        // Floating Mini Controls (top-right corner)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(OverlayScrimBg)
                .border(1.dp, OverlayScrimInk.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isLocked && hasDownloadableMedia) {
                when {
                    isDownloadingCurrent -> Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = accentColor,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    isSavedCurrent -> MiniOverlayIcon(
                        icon = Icons.Rounded.CheckCircle,
                        tint = Color(0xFF34D399),
                        contentDescription = "Saved in Vault",
                        onClick = onOpenDownloadSheet
                    )
                    else -> MiniOverlayIcon(
                        icon = Icons.Rounded.Download,
                        tint = accentColor,
                        contentDescription = "Download",
                        onClick = onOpenDownloadSheet
                    )
                }
            }
            if (!isLocked) {
                MiniOverlayIcon(
                    icon = Icons.Rounded.ScreenRotation,
                    tint = OverlayScrimInk,
                    contentDescription = "Rotate",
                    onClick = {
                        activity?.let { act ->
                            val cur = act.resources.configuration.orientation
                            act.requestedOrientation = if (cur == Configuration.ORIENTATION_LANDSCAPE) {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                        }
                    }
                )
            }
            MiniOverlayIcon(
                icon = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                tint = if (isLocked) accentColor else OverlayScrimInk,
                contentDescription = if (isLocked) "Unlock" else "Lock",
                onClick = { isLocked = !isLocked }
            )
            if (!isLocked) {
                MiniOverlayIcon(
                    icon = Icons.Rounded.Close,
                    tint = OverlayScrimInk,
                    contentDescription = "Exit Fullscreen",
                    onClick = onExitFullscreen
                )
            }
        }

        AnimatedVisibility(
            visible = isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        ) {
            Text(
                text = "Screen Locked • Tap lock icon to unlock",
                color = OverlayScrimInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(OverlayScrimBg)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun MiniOverlayIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(OverlayScrimInk.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
    }
}

private class GestureInterceptFrameLayout(
    context: Context,
    private val isLockedProvider: () -> Boolean,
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
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isLockedProvider()) return true
        if (dragMode == 1) {
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    val h = height.toFloat().coerceAtLeast(400f)
                    val delta = (downY - event.y) / (h * 0.65f)
                    onVerticalDragUpdate(dragIsLeft, dragStartLevel + delta)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragMode = 0
                    onVerticalDragEnd()
                }
            }
            return true
        }
        if (dragMode == 2) {
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    val w = width.toFloat().coerceAtLeast(400f)
                    val fraction = (event.x - downX) / w
                    lastHorizontalDeltaMs = (fraction * 120_000f).toLong()
                    onHorizontalDragUpdate(lastHorizontalDeltaMs)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragMode = 0
                    onHorizontalDragEnd(lastHorizontalDeltaMs)
                }
            }
            return true
        }
        return gestureDetector.onTouchEvent(event) || super.onTouchEvent(event)
    }
}
