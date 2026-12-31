package com.ronnyapps.ronnybrowser.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

/**
 * Centralized subtle micro-haptics helper honoring both Ronny's "Tactile Haptics" setting
 * and Android's system haptic preference (never passes FLAG_IGNORE_VIEW_SETTING).
 */
class RonnyHaptics(
    private val view: View?,
    private val enabled: Boolean
) {
    /** Ultra-light tick: tab swipe detents, swatches, scrub/speed ticks, PIN keypad. */
    fun tick() {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Crisp micro tap: Ronny Button (R), nav controls, toggles, bookmark star. */
    fun tap() {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            HapticFeedbackConstants.CONTEXT_CLICK
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /** Crisp confirmation: starting Vault download, saving bookmark, passcode unlock. */
    fun confirm() {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /** Subtle reject: wrong 4-digit passcode paired with horizontal shake. */
    fun reject() {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }
}

val LocalRonnyHaptics = staticCompositionLocalOf {
    RonnyHaptics(view = null, enabled = false)
}

@Composable
fun rememberRonnyHaptics(enabled: Boolean): RonnyHaptics {
    val view = LocalView.current
    return remember(view, enabled) { RonnyHaptics(view, enabled) }
}
