package com.ronnyapps.ronnybrowser.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ronnyapps.ronnybrowser.ui.icons.RonnyIcons
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyHaptics
import com.ronnyapps.ronnybrowser.ui.theme.RonnyMotion
import com.ronnyapps.ronnybrowser.ui.theme.ronnySpecularBorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

enum class StatusPillTone {
    DEFAULT,
    ACCENT,
    SUCCESS,
    ERROR
}

data class StatusPillAction(
    val label: String,
    val accent: Boolean = true,
    val onClick: () -> Unit
)

data class StatusPillEvent(
    val id: Long,
    val message: String,
    val icon: ImageVector? = null,
    val tone: StatusPillTone = StatusPillTone.DEFAULT,
    val durationMs: Long = 2500L,
    val actions: List<StatusPillAction> = emptyList(),
    val onTap: (() -> Unit)? = null
)

/**
 * App-wide Dynamic Island-style status feedback dispatcher.
 * Brief frosted pills anchored neatly below the status bar (never persistent).
 */
object RonnyStatusPillController {
    private val idGen = AtomicLong(1L)
    private val _current = MutableStateFlow<StatusPillEvent?>(null)
    val current: StateFlow<StatusPillEvent?> = _current.asStateFlow()

    fun show(
        message: String,
        icon: ImageVector? = RonnyIcons.CheckCircle,
        tone: StatusPillTone = StatusPillTone.DEFAULT,
        durationMs: Long = 2500L,
        actions: List<StatusPillAction> = emptyList(),
        onTap: (() -> Unit)? = null
    ) {
        _current.value = StatusPillEvent(
            id = idGen.getAndIncrement(),
            message = message,
            icon = icon,
            tone = tone,
            durationMs = if (actions.isNotEmpty() && durationMs < 4200L) 4500L else durationMs,
            actions = actions,
            onTap = onTap
        )
    }

    fun dismiss(eventId: Long? = null) {
        val cur = _current.value ?: return
        if (eventId == null || cur.id == eventId) {
            _current.value = null
        }
    }
}

@Composable
fun RonnyStatusPillHost(
    modifier: Modifier = Modifier
) {
    val event by RonnyStatusPillController.current.collectAsState()
    val ext = LocalRonnyColors.current
    val haptics = LocalRonnyHaptics.current

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = RonnyMotion.impactFloat(),
        label = "pill_drag_y"
    )

    LaunchedEffect(event?.id) {
        val active = event ?: return@LaunchedEffect
        dragOffsetY = 0f
        delay(active.durationMs.coerceAtLeast(1500L))
        RonnyStatusPillController.dismiss(active.id)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(950f)
            .statusBarsPadding()
            .padding(top = 8.dp, start = 14.dp, end = 14.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = event,
            transitionSpec = {
                (slideInVertically(RonnyMotion.impactIntOffset()) { -it } +
                    scaleIn(initialScale = 0.72f, animationSpec = RonnyMotion.impactFloat()) +
                    fadeIn(RonnyMotion.SmoothEase)) togetherWith
                    (slideOutVertically(RonnyMotion.impactIntOffset()) { -it } +
                        scaleOut(targetScale = 0.78f, animationSpec = RonnyMotion.impactFloat()) +
                        fadeOut(RonnyMotion.ScreenFade))
            },
            label = "dynamic_island_status_pill"
        ) { currentEvent ->
            if (currentEvent != null) {
                val pillShape = RoundedCornerShape(28.dp)
                val iconTint = when (currentEvent.tone) {
                    StatusPillTone.ACCENT -> ext.accentPrimary
                    StatusPillTone.SUCCESS -> Color(0xFF34D399)
                    StatusPillTone.ERROR -> MaterialTheme.colorScheme.error
                    StatusPillTone.DEFAULT -> MaterialTheme.colorScheme.onSurface
                }
                val glowColor = when (currentEvent.tone) {
                    StatusPillTone.ACCENT -> ext.accentPrimary
                    StatusPillTone.SUCCESS -> Color(0xFF34D399)
                    StatusPillTone.ERROR -> MaterialTheme.colorScheme.error
                    StatusPillTone.DEFAULT -> null
                }
                val surfaceAlpha = if (ext.isDark) 0.92f else 0.96f

                Surface(
                    shape = pillShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = surfaceAlpha),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .graphicsLayer { translationY = animatedDragY.coerceAtMost(14f) }
                        .ronnySpecularBorder(shape = pillShape, width = 0.75.dp, accentGlow = glowColor)
                        .clip(pillShape)
                        .pointerInput(currentEvent.id) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragOffsetY < -36f) {
                                        haptics.tick()
                                        RonnyStatusPillController.dismiss(currentEvent.id)
                                    }
                                    dragOffsetY = 0f
                                },
                                onDragCancel = { dragOffsetY = 0f },
                                onVerticalDrag = { _, dy ->
                                    dragOffsetY = (dragOffsetY + dy).coerceIn(-140f, 14f)
                                }
                            )
                        }
                        .then(
                            if (currentEvent.onTap != null) {
                                Modifier.clickable {
                                    haptics.tap()
                                    val action = currentEvent.onTap
                                    RonnyStatusPillController.dismiss(currentEvent.id)
                                    action()
                                }
                            } else if (currentEvent.actions.isEmpty()) {
                                Modifier.clickable {
                                    RonnyStatusPillController.dismiss(currentEvent.id)
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (currentEvent.icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(iconTint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = currentEvent.icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = currentEvent.message,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        currentEvent.actions.forEach { act ->
                            Text(
                                text = act.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (act.accent) ext.accentPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (act.accent) ext.accentPrimary.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceContainer
                                    )
                                    .clickable {
                                        haptics.tap()
                                        RonnyStatusPillController.dismiss(currentEvent.id)
                                        act.onClick()
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
