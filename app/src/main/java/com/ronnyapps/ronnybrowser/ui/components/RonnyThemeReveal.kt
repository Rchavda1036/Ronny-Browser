package com.ronnyapps.ronnybrowser.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.zIndex
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import kotlin.math.hypot
import kotlin.math.max

data class ThemeRevealEvent(
    val id: Long,
    val centerX: Float,
    val centerY: Float,
    val targetColor: Color
)

/**
 * Lightweight Telegram-style circular reveal controller triggered when switching themes.
 * Stores only the tap origin and target theme background color for a 420ms GPU Canvas ring/wash reveal.
 */
object RonnyThemeRevealController {
    var currentEvent by mutableStateOf<ThemeRevealEvent?>(null)
        private set

    fun trigger(centerX: Float, centerY: Float, targetColor: Color) {
        currentEvent = ThemeRevealEvent(
            id = System.nanoTime(),
            centerX = centerX,
            centerY = centerY,
            targetColor = targetColor
        )
    }

    fun clear(eventId: Long) {
        if (currentEvent?.id == eventId) {
            currentEvent = null
        }
    }
}

@Composable
fun RonnyThemeRevealOverlay(modifier: Modifier = Modifier) {
    val event = RonnyThemeRevealController.currentEvent ?: return
    val progress = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = RonnyMotion.SmoothEasing)
        )
        RonnyThemeRevealController.clear(event.id)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .zIndex(900f)
    ) {
        val cx = if (event.centerX > 0f) event.centerX else size.width / 2f
        val cy = if (event.centerY > 0f) event.centerY else size.height / 2f
        val maxR = max(
            max(hypot(cx, cy), hypot(size.width - cx, cy)),
            max(hypot(cx, size.height - cy), hypot(size.width - cx, size.height - cy))
        )
        val p = progress.value
        val radius = maxR * p
        val washAlpha = (1f - p) * 0.58f
        val ringAlpha = (1f - p) * 0.45f

        drawCircle(
            color = event.targetColor.copy(alpha = washAlpha),
            radius = radius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = ringAlpha),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 3f)
        )
    }
}
