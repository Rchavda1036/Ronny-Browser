package com.ronnyapps.ronnybrowser.ui.icons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import kotlin.math.cos
import kotlin.math.sin

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * Lucide-spec (24dp viewport, 1.75 stroke, round cap/join) animated Play ↔ Pause morph.
 * Smoothly morphs the two vertical pause bars into the play triangle over 220ms.
 */
@Composable
fun AnimatedPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier.size(34.dp)
) {
    val t by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = RonnyMotion.SmoothEasing),
        label = "play_pause_morph"
    )

    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(
            width = 1.75f * ((sx + sy) / 2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Left bar morphs into left half of play triangle
        val left = Path().apply {
            moveTo(lerpF(7.2f, 6.2f, t) * sx, lerpF(4.4f, 5.2f, t) * sy)
            lineTo(lerpF(13.2f, 9.8f, t) * sx, lerpF(8.1f, 5.2f, t) * sy)
            lineTo(lerpF(13.2f, 9.8f, t) * sx, lerpF(15.9f, 18.8f, t) * sy)
            lineTo(lerpF(7.2f, 6.2f, t) * sx, lerpF(19.6f, 18.8f, t) * sy)
            close()
        }
        // Right bar morphs into tip half of play triangle
        val right = Path().apply {
            moveTo(lerpF(13.0f, 14.2f, t) * sx, lerpF(8.0f, 5.2f, t) * sy)
            lineTo(lerpF(19.2f, 17.8f, t) * sx, lerpF(12.0f, 5.2f, t) * sy)
            lineTo(lerpF(19.2f, 17.8f, t) * sx, lerpF(12.0f, 18.8f, t) * sy)
            lineTo(lerpF(13.0f, 14.2f, t) * sx, lerpF(16.0f, 18.8f, t) * sy)
            close()
        }
        drawPath(left, color = tint, style = stroke)
        drawPath(left, color = tint.copy(alpha = 0.92f))
        drawPath(right, color = tint, style = stroke)
        drawPath(right, color = tint.copy(alpha = 0.92f))
    }
}

/**
 * Lucide-spec Reload ↔ Stop (X) icon. Spin-morphs the circular reload arrow into a crisp X
 * while loading and back when finished.
 */
@Composable
fun AnimatedReloadStopIcon(
    isLoading: Boolean,
    tint: Color,
    modifier: Modifier = Modifier.size(17.dp)
) {
    val morph by animateFloatAsState(
        targetValue = if (isLoading) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = RonnyMotion.SmoothEasing),
        label = "reload_stop_morph"
    )
    val spin = if (isLoading) {
        val inf = rememberInfiniteTransition(label = "reload_spin")
        val deg by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
            label = "reload_deg"
        )
        deg
    } else 0f

    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val sw = 1.75f * ((sx + sy) / 2f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Reload circular arrow fades & rotates out
        if (morph < 0.99f) {
            val reloadAlpha = (1f - morph).coerceIn(0f, 1f)
            val rot = morph * 110f + spin * (1f - morph) * 0.25f
            rotate(degrees = rot) {
                drawArc(
                    color = tint.copy(alpha = reloadAlpha),
                    startAngle = -55f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(3.5f * sx, 3.5f * sy),
                    size = Size(17f * sx, 17f * sy),
                    style = stroke
                )
                val arrow = Path().apply {
                    moveTo(15.2f * sx, 3.2f * sy)
                    lineTo(20.6f * sx, 3.2f * sy)
                    lineTo(20.6f * sx, 8.6f * sy)
                }
                drawPath(arrow, color = tint.copy(alpha = reloadAlpha), style = stroke)
            }
        }

        // Stop X rotates & scales cleanly in
        if (morph > 0.01f) {
            val xAlpha = morph.coerceIn(0f, 1f)
            val scale = 0.65f + 0.35f * morph
            val half = 6f * scale
            rotate(degrees = (1f - morph) * -75f) {
                drawLine(
                    color = tint.copy(alpha = xAlpha),
                    start = Offset((12f - half) * sx, (12f - half) * sy),
                    end = Offset((12f + half) * sx, (12f + half) * sy),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint.copy(alpha = xAlpha),
                    start = Offset((12f + half) * sx, (12f - half) * sy),
                    end = Offset((12f - half) * sx, (12f + half) * sy),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Lucide-spec Ad-Blocker Shield On ↔ Slashed.
 * Smoothly draws/erases the diagonal slash stroke alongside color crossfade.
 */
@Composable
fun AnimatedShieldIcon(
    enabled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    val slashProgress by animateFloatAsState(
        targetValue = if (enabled) 0f else 1f,
        animationSpec = tween(durationMillis = 240, easing = RonnyMotion.SmoothEasing),
        label = "shield_slash"
    )

    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val sw = 1.75f * ((sx + sy) / 2f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val shield = Path().apply {
            moveTo(12f * sx, 2.5f * sy)
            lineTo(19.5f * sx, 5.8f * sy)
            lineTo(19.5f * sx, 11.4f * sy)
            cubicTo(19.5f * sx, 16.2f * sy, 16.2f * sx, 19.8f * sy, 12f * sx, 21.6f * sy)
            cubicTo(7.8f * sx, 19.8f * sy, 4.5f * sx, 16.2f * sy, 4.5f * sx, 11.4f * sy)
            lineTo(4.5f * sx, 5.8f * sy)
            close()
        }

        // Filled shield fades gently when disabled
        drawPath(shield, color = tint.copy(alpha = (1f - slashProgress * 0.72f).coerceIn(0.15f, 1f)))
        drawPath(shield, color = tint, style = stroke)

        // Subtle inner checkmark when protecting
        if (slashProgress < 0.85f) {
            val checkAlpha = (1f - slashProgress * 1.4f).coerceIn(0f, 1f)
            val check = Path().apply {
                moveTo(9.0f * sx, 12.1f * sy)
                lineTo(11.1f * sx, 14.3f * sy)
                lineTo(15.2f * sx, 9.9f * sy)
            }
            drawPath(
                check,
                color = Color.White.copy(alpha = checkAlpha * 0.92f),
                style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Diagonal slash draws across when disabled
        if (slashProgress > 0.02f) {
            val endX = lerpF(3.2f, 20.8f, slashProgress) * sx
            val endY = lerpF(3.2f, 20.8f, slashProgress) * sy
            drawLine(
                color = tint,
                start = Offset(3.2f * sx, 3.2f * sy),
                end = Offset(endX, endY),
                strokeWidth = sw * 1.1f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Lucide-spec Bookmark Star Outline ↔ Filled with ImpactSpring scale-pop (0.82 -> 1.15 -> 1.0).
 */
@Composable
fun AnimatedBookmarkStarIcon(
    bookmarked: Boolean,
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    val fillAlpha by animateFloatAsState(
        targetValue = if (bookmarked) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = RonnyMotion.SmoothEasing),
        label = "star_fill"
    )
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(bookmarked) {
        if (bookmarked) {
            popScale.snapTo(0.82f)
            popScale.animateTo(1.15f, tween(110, easing = RonnyMotion.SmoothEasing))
            popScale.animateTo(1.0f, RonnyMotion.impactFloat())
        } else {
            popScale.animateTo(0.90f, tween(90))
            popScale.animateTo(1.0f, RonnyMotion.impactFloat())
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = popScale.value
            scaleY = popScale.value
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.44f
        val innerR = outerR * 0.46f
        val sw = 1.75f * (size.minDimension / 24f)

        val star = Path().apply {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outerR else innerR
                val angle = Math.toRadians((-90.0 + i * 36.0))
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }

        if (fillAlpha > 0.01f) {
            drawPath(star, color = tint.copy(alpha = fillAlpha))
        }
        drawPath(
            star,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
