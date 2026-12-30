package com.ronnyapps.ronnybrowser.security

import android.content.Context
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom

object PasscodeManager {
    private const val SALT_BYTES = 16

    fun hashPin(pin: String, saltBase64: String? = null): Pair<String, String> {
        val salt = if (!saltBase64.isNullOrBlank()) {
            Base64.decode(saltBase64, Base64.NO_WRAP)
        } else {
            ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        }
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        // Multiple rounds for stronger offline resistance
        var hash = digest.digest(pin.toByteArray(Charsets.UTF_8))
        repeat(1000) {
            digest.reset()
            digest.update(salt)
            hash = digest.digest(hash)
        }
        val encodedSalt = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hexHash = hash.joinToString("") { "%02x".format(it) }
        return encodedSalt to hexHash
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashHex: String): Boolean {
        if (saltBase64.isBlank() || expectedHashHex.isBlank()) return false
        val (_, computedHex) = hashPin(pin, saltBase64)
        return MessageDigest.isEqual(
            computedHex.toByteArray(Charsets.UTF_8),
            expectedHashHex.toByteArray(Charsets.UTF_8)
        )
    }

    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val res = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return res == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun promptBiometric(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText("Use Passcode")
            .build()
        prompt.authenticate(info)
    }
}
