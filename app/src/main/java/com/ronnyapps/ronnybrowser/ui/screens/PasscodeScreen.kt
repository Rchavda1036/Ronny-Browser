package com.ronnyapps.ronnybrowser.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.ronnyapps.ronnybrowser.security.PasscodeManager
import com.ronnyapps.ronnybrowser.ui.components.RonnyBrandBadge
import com.ronnyapps.ronnybrowser.ui.theme.LocalRonnyColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class PasscodeMode {
    UNLOCK,
    SETUP,
    CHANGE,
    DISABLE
}

@Composable
fun PasscodeScreen(
    mode: PasscodeMode,
    title: String,
    subtitle: String,
    saltBase64: String,
    expectedHashHex: String,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit,
    onNewPinSaved: (saltBase64: String, hashHex: String) -> Unit = { _, _ -> },
    onDisabled: () -> Unit = {},
    onCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val ext = LocalRonnyColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val canUseBiometrics = remember(context, biometricEnabled, mode) {
        biometricEnabled &&
            (mode == PasscodeMode.UNLOCK || mode == PasscodeMode.DISABLE) &&
            activity != null &&
            PasscodeManager.isBiometricAvailable(context)
    }

    // Step machine for SETUP / CHANGE
    // SETUP: 0=Enter new, 1=Confirm new
    // CHANGE: -1=Verify old, 0=Enter new, 1=Confirm new
    var step by remember(mode) { mutableStateOf(if (mode == PasscodeMode.CHANGE) -1 else 0) }
    var firstNewPin by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    val displayHeading = when {
        mode == PasscodeMode.UNLOCK -> title
        mode == PasscodeMode.DISABLE -> "Confirm Current Passcode"
        mode == PasscodeMode.CHANGE && step == -1 -> "Enter Current Passcode"
        step == 0 -> "Set 4-Digit Passcode"
        else -> "Confirm New Passcode"
    }
    val displaySub = errorMsg ?: when {
        mode == PasscodeMode.UNLOCK -> subtitle
        mode == PasscodeMode.DISABLE -> "Enter your 4-digit PIN to disable lock"
        mode == PasscodeMode.CHANGE && step == -1 -> "Verify your existing PIN first"
        step == 0 -> "Choose a 4-digit PIN for Ronny Browser"
        else -> "Re-enter the 4 digits to confirm"
    }

    LaunchedEffect(canUseBiometrics) {
        if (canUseBiometrics && mode == PasscodeMode.UNLOCK && activity != null) {
            delay(180L)
            PasscodeManager.promptBiometric(
                activity = activity,
                title = title,
                subtitle = "Use fingerprint or face to unlock",
                onSuccess = onUnlocked,
                onError = { }
            )
        }
    }

    fun triggerError(msg: String) {
        errorMsg = msg
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            listOf(-22f, 22f, -16f, 16f, -8f, 8f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
            delay(220L)
            entered = ""
        }
    }

    fun handleCompletePin(pin: String) {
        when (mode) {
            PasscodeMode.UNLOCK -> {
                if (PasscodeManager.verifyPin(pin, saltBase64, expectedHashHex)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUnlocked()
                } else {
                    triggerError("Incorrect passcode. Try again.")
                }
            }
            PasscodeMode.DISABLE -> {
                if (PasscodeManager.verifyPin(pin, saltBase64, expectedHashHex)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDisabled()
                } else {
                    triggerError("Incorrect current passcode.")
                }
            }
            PasscodeMode.SETUP -> {
                if (step == 0) {
                    firstNewPin = pin
                    entered = ""
                    errorMsg = null
                    step = 1
                } else {
                    if (pin == firstNewPin) {
                        val (salt, hash) = PasscodeManager.hashPin(pin)
                        onNewPinSaved(salt, hash)
                    } else {
                        firstNewPin = ""
                        step = 0
                        triggerError("Passcodes did not match. Start over.")
                    }
                }
            }
            PasscodeMode.CHANGE -> {
                when (step) {
                    -1 -> {
                        if (PasscodeManager.verifyPin(pin, saltBase64, expectedHashHex)) {
                            entered = ""
                            errorMsg = null
                            step = 0
                        } else {
                            triggerError("Incorrect current passcode.")
                        }
                    }
                    0 -> {
                        firstNewPin = pin
                        entered = ""
                        errorMsg = null
                        step = 1
                    }
                    else -> {
                        if (pin == firstNewPin) {
                            val (salt, hash) = PasscodeManager.hashPin(pin)
                            onNewPinSaved(salt, hash)
                        } else {
                            firstNewPin = ""
                            step = 0
                            triggerError("Passcodes did not match. Try again.")
                        }
                    }
                }
            }
        }
    }

    fun appendDigit(d: String) {
        if (entered.length >= 4) return
        errorMsg = null
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        entered += d
        if (entered.length == 4) {
            scope.launch {
                delay(90L)
                handleCompletePin(entered)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header
        Column(
            modifier = Modifier.padding(top = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (mode == PasscodeMode.UNLOCK) {
                RonnyBrandBadge(size = 64.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ext.accentPrimary.copy(alpha = 0.14f))
                        .border(1.dp, ext.accentPrimary.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = ext.accentPrimary, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = displayHeading,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = displaySub,
                style = MaterialTheme.typography.bodyMedium,
                color = if (errorMsg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(30.dp))

            // 4 Animated Dot Indicators
            Row(
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { index ->
                    val filled = index < entered.length
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled) 1.22f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "pin_dot_$index"
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .scale(dotScale)
                            .clip(CircleShape)
                            .background(
                                when {
                                    errorMsg != null && filled -> MaterialTheme.colorScheme.error
                                    filled -> ext.accentPrimary
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .border(
                                width = 1.2.dp,
                                color = when {
                                    errorMsg != null -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                    filled -> ext.accentPrimary
                                    else -> MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape
                            )
                    )
                }
            }
        }

        // Minimal 3x4 Numeric Keypad
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            ).forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEach { digit ->
                        KeypadCircle(label = digit) { appendDigit(digit) }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Biometric Quick Unlock Slot
                if (canUseBiometrics && activity != null) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable {
                                PasscodeManager.promptBiometric(
                                    activity = activity,
                                    title = title,
                                    subtitle = "Use fingerprint or face to unlock",
                                    onSuccess = {
                                        if (mode == PasscodeMode.DISABLE) onDisabled() else onUnlocked()
                                    },
                                    onError = { msg -> errorMsg = msg }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Fingerprint,
                            contentDescription = "Biometric Unlock",
                            tint = ext.accentPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.size(72.dp))
                }

                KeypadCircle(label = "0") { appendDigit("0") }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable(enabled = entered.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            entered = entered.dropLast(1)
                            errorMsg = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace",
                        tint = if (entered.isNotEmpty()) MaterialTheme.colorScheme.onBackground
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (onCancel != null) {
                TextButton(onClick = onCancel) {
                    Text(
                        "Cancel",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun KeypadCircle(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 26.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
