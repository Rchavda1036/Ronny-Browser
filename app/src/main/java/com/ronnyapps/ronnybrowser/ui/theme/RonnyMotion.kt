package com.ronnyapps.ronnybrowser.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Centralized flagship weighted motion & physics engine for Ronny Browser.
 * All springs deliberately travel with physical impact, subtle overshoot, and soft settle.
 */
object RonnyMotion {
    val ImpactDamping = 0.74f
    val ImpactStiffness = 260f

    val WeightedDamping = 0.82f
    val WeightedStiffness = 220f

    val SmoothEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    fun impactFloat(): SpringSpec<Float> =
        spring(dampingRatio = ImpactDamping, stiffness = ImpactStiffness)

    fun impactIntOffset(): SpringSpec<IntOffset> =
        spring(dampingRatio = ImpactDamping, stiffness = ImpactStiffness)

    fun impactDp(): SpringSpec<Dp> =
        spring(dampingRatio = ImpactDamping, stiffness = ImpactStiffness)

    fun weightedFloat(): SpringSpec<Float> =
        spring(dampingRatio = WeightedDamping, stiffness = WeightedStiffness)

    fun weightedIntOffset(): SpringSpec<IntOffset> =
        spring(dampingRatio = WeightedDamping, stiffness = WeightedStiffness)

    fun impactIntSize(): SpringSpec<IntSize> =
        spring(dampingRatio = ImpactDamping, stiffness = ImpactStiffness)

    fun weightedIntSize(): SpringSpec<IntSize> =
        spring(dampingRatio = WeightedDamping, stiffness = WeightedStiffness)

    fun weightedDp(): SpringSpec<Dp> =
        spring(dampingRatio = WeightedDamping, stiffness = WeightedStiffness)

    val SmoothEase: TweenSpec<Float> =
        tween(durationMillis = 340, easing = SmoothEasing)

    val ScreenFade: TweenSpec<Float> =
        tween(durationMillis = 340, easing = SmoothEasing)

    val HudFade: TweenSpec<Float> =
        tween(durationMillis = 300, easing = SmoothEasing)

    val ColorCrossfade: TweenSpec<Color> =
        tween(durationMillis = 340, easing = SmoothEasing)

    val PressRebound: SpringSpec<Float> =
        spring(dampingRatio = 0.65f, stiffness = 320f)

    val DefaultSpringFloat: SpringSpec<Float> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = ImpactStiffness)
}

/**
 * GPU-accelerated tactile press impact modifier using PointerEventPass.Initial so it never
 * steals clicks, long-clicks, or drags from child or sibling modifiers.
 */
fun Modifier.ronnyPressScale(pressedScale: Float = 0.94f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = RonnyMotion.PressRebound,
        label = "ronny_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
                pressed = false
            }
        }
}
