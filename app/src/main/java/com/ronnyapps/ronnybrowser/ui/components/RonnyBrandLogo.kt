package com.ronnyapps.ronnybrowser.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun RonnyBrandBadge(
    size: Dp = 64.dp,
    primaryColor: Color = Color(0xFF38BDF8),
    secondaryColor: Color = Color(0xFFC084FC),
    isIncognito: Boolean = false
) {
    val startCol = if (isIncognito) Color(0xFFC084FC) else primaryColor
    val endCol = if (isIncognito) Color(0xFF818CF8) else secondaryColor
    val corner = size * 0.28f

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A0F1E), Color(0xFF16213F)),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(startCol.copy(alpha = 0.5f), endCol.copy(alpha = 0.25f))
                ),
                shape = RoundedCornerShape(corner)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.78f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val grad = Brush.linearGradient(listOf(startCol, endCol))

            // Geometric R spine & loop
            val rPath = Path().apply {
                moveTo(w * 0.27f, h * 0.74f)
                lineTo(w * 0.27f, h * 0.24f)
                lineTo(w * 0.56f, h * 0.24f)
                cubicTo(w * 0.76f, h * 0.24f, w * 0.81f, h * 0.34f, w * 0.81f, h * 0.43f)
                cubicTo(w * 0.81f, h * 0.52f, w * 0.74f, h * 0.58f, w * 0.56f, h * 0.58f)
                lineTo(w * 0.38f, h * 0.58f)
            }
            drawPath(rPath, brush = grad, style = stroke)

            // Fluid wave leg
            val legPath = Path().apply {
                moveTo(w * 0.52f, h * 0.58f)
                cubicTo(w * 0.62f, h * 0.58f, w * 0.67f, h * 0.65f, w * 0.73f, h * 0.72f)
                cubicTo(w * 0.76f, h * 0.75f, w * 0.79f, h * 0.76f, w * 0.84f, h * 0.75f)
            }
            drawPath(legPath, brush = grad, style = stroke)

            // Play triangle inside R loop
            val playPath = Path().apply {
                moveTo(w * 0.45f, h * 0.35f)
                lineTo(w * 0.64f, h * 0.42f)
                lineTo(w * 0.45f, h * 0.49f)
                close()
            }
            drawPath(playPath, color = Color.White.copy(alpha = 0.94f))

            // Wave accent underneath
            val wave = Path().apply {
                moveTo(w * 0.20f, h * 0.86f)
                quadraticBezierTo(w * 0.40f, h * 0.78f, w * 0.55f, h * 0.86f)
                quadraticBezierTo(w * 0.70f, h * 0.93f, w * 0.86f, h * 0.83f)
            }
            drawPath(
                wave,
                brush = grad,
                style = Stroke(width = w * 0.042f, cap = StrokeCap.Round)
            )
        }
    }
}
