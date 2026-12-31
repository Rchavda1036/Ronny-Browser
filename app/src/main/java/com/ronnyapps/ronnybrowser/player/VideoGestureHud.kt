package com.ronnyapps.ronnybrowser.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.core.FormatUtils
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import kotlin.math.abs

enum class HudAdjustType { BRIGHTNESS, VOLUME }

data class VerticalHudState(
    val visible: Boolean = false,
    val type: HudAdjustType = HudAdjustType.VOLUME,
    val level: Float = 0.5f
)

data class DoubleTapHudState(
    val visible: Boolean = false,
    val isForward: Boolean = true,
    val accumulatedSeconds: Int = 10,
    val triggerCount: Int = 0
)

data class ScrubHudState(
    val visible: Boolean = false,
    val deltaMs: Long = 0L,
    val targetMs: Long = 0L,
    val durationMs: Long = 0L
)

private val ScrimBg = Color(0xD90A0C12)
private val ScrimInk = Color(0xFFF8FAFC)

@Composable
fun VerticalAdjustHud(
    state: VerticalHudState,
    accentColor: Color,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animatedFill by animateFloatAsState(
        targetValue = state.level.coerceIn(0f, 1f),
        animationSpec = RonnyMotion.impactFloat(),
        label = "hud_fill"
    )
    val percent = (state.level.coerceIn(0f, 1f) * 100f).toInt()
    val icon = when (state.type) {
        HudAdjustType.BRIGHTNESS -> when {
            percent < 30 -> Icons.Rounded.BrightnessLow
            percent < 70 -> Icons.Rounded.BrightnessMedium
            else -> Icons.Rounded.BrightnessHigh
        }
        HudAdjustType.VOLUME -> when {
            percent == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
            percent < 45 -> Icons.AutoMirrored.Rounded.VolumeDown
            else -> Icons.AutoMirrored.Rounded.VolumeUp
        }
    }

    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn(RonnyMotion.HudFade) + scaleIn(initialScale = 0.88f, animationSpec = RonnyMotion.impactFloat()),
        exit = fadeOut(RonnyMotion.HudFade) + scaleOut(targetScale = 0.90f, animationSpec = RonnyMotion.weightedFloat()),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(ScrimBg)
                .border(1.dp, ScrimInk.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                .padding(horizontal = if (isTablet) 18.dp else 14.dp, vertical = if (isTablet) 20.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(if (isTablet) 26.dp else 22.dp)
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(if (isTablet) 10.dp else 8.dp)
                    .height(if (isTablet) 144.dp else 110.dp)
                    .clip(CircleShape)
                    .background(ScrimInk.copy(alpha = 0.18f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .width(if (isTablet) 10.dp else 8.dp)
                        .fillMaxHeight(animatedFill)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(accentColor, accentColor.copy(alpha = 0.65f))
                            )
                        )
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "$percent%",
                color = ScrimInk,
                fontSize = if (isTablet) 13.5.sp else 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun DoubleTapRippleHud(
    state: DoubleTapHudState,
    accentColor: Color,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn(RonnyMotion.HudFade) + scaleIn(initialScale = 0.94f, animationSpec = RonnyMotion.impactFloat()),
        exit = fadeOut(RonnyMotion.HudFade),
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val path = Path()
                if (state.isForward) {
                    path.moveTo(w, 0f)
                    path.lineTo(w * 0.68f, 0f)
                    path.quadraticTo(w * 0.44f, h * 0.5f, w * 0.68f, h)
                    path.lineTo(w, h)
                    path.close()
                } else {
                    path.moveTo(0f, 0f)
                    path.lineTo(w * 0.32f, 0f)
                    path.quadraticTo(w * 0.56f, h * 0.5f, w * 0.32f, h)
                    path.lineTo(0f, h)
                    path.close()
                }
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.28f),
                            ScrimInk.copy(alpha = 0.06f)
                        ),
                        center = Offset(if (state.isForward) w * 0.85f else w * 0.15f, h * 0.5f),
                        radius = Size(w * 0.6f, h).maxDimension * 0.7f
                    )
                )
            }

            Column(
                modifier = Modifier
                    .align(if (state.isForward) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = if (isTablet) 72.dp else 42.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isTablet) 72.dp else 58.dp)
                        .clip(CircleShape)
                        .background(ScrimInk.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isForward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                        contentDescription = null,
                        tint = ScrimInk,
                        modifier = Modifier.size(if (isTablet) 36.dp else 30.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (state.isForward) "+${state.accumulatedSeconds}s" else "-${state.accumulatedSeconds}s",
                    color = ScrimInk,
                    fontSize = if (isTablet) 17.sp else 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ScrubPreviewHud(
    state: ScrubHudState,
    accentColor: Color,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn(RonnyMotion.HudFade) + scaleIn(initialScale = 0.90f, animationSpec = RonnyMotion.impactFloat()),
        exit = fadeOut(RonnyMotion.HudFade) + scaleOut(targetScale = 0.92f, animationSpec = RonnyMotion.weightedFloat()),
        modifier = modifier
    ) {
        val sign = if (state.deltaMs >= 0) "+" else "-"
        val deltaText = "$sign${FormatUtils.formatDuration(abs(state.deltaMs))}"
        val targetText = FormatUtils.formatDuration(state.targetMs)
        val totalText = FormatUtils.formatDuration(state.durationMs)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(ScrimBg)
                .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(24.dp))
                .padding(horizontal = if (isTablet) 24.dp else 20.dp, vertical = if (isTablet) 14.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = deltaText,
                color = accentColor,
                fontSize = if (isTablet) 18.sp else 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(text = "•", color = ScrimInk.copy(alpha = 0.5f), fontSize = if (isTablet) 17.sp else 15.sp)
            Text(
                text = if (state.durationMs > 0L) "$targetText / $totalText" else targetText,
                color = ScrimInk,
                fontSize = if (isTablet) 17.sp else 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
