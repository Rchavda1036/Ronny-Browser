package com.ronnyapps.ronnybrowser.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion

/**
 * Smooth, GPU-animated radial pie-chart progress indicator drawn on Compose Canvas.
 * Used both on the bottom dock's 1-tap Downloads icon and alongside active download cards.
 */
@Composable
fun DownloadPieProgress(
    progress: Float,
    accentColor: Color,
    size: Dp = 26.dp,
    trackAlpha: Float = 0.20f,
    fillAlpha: Float = 0.90f,
    modifier: Modifier = Modifier,
    centerContent: @Composable (() -> Unit)? = null
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = RonnyMotion.weightedFloat(),
        label = "dl_pie_progress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)

            // Soft circular base disc
            drawCircle(
                color = accentColor.copy(alpha = trackAlpha),
                radius = (this.size.minDimension - stroke) / 2f
            )

            // Radial pie-chart slice fill
            val sweep = (animProgress * 360f).coerceIn(10f, 360f)
            drawArc(
                color = accentColor.copy(alpha = fillAlpha),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(inset, inset),
                size = arcSize
            )

            // Crisp hairline outer ring
            drawCircle(
                color = accentColor.copy(alpha = 0.45f),
                radius = (this.size.minDimension - stroke) / 2f,
                style = Stroke(width = stroke)
            )
        }
        centerContent?.invoke()
    }
}
