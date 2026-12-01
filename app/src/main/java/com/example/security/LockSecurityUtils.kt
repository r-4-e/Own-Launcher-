package com.example.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import java.security.MessageDigest
import java.security.SecureRandom

object LockSecurityUtils {

    const val MAX_FOLDER_APPS = 18
    const val FOLDER_APPS_PER_PAGE = 9

    private val hexChars = "0123456789abcdef".toCharArray()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.toHexString()
    }

    fun hashPasscode(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin".toByteArray(Charsets.UTF_8)
        return digest.digest(input).toHexString()
    }

    fun verifyPasscode(pin: String, salt: String, expectedHash: String): Boolean {
        if (pin.isBlank() || salt.isBlank() || expectedHash.isBlank()) return false
        val actual = hashPasscode(pin, salt).toByteArray(Charsets.UTF_8)
        val expected = expectedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    fun isValidPasscode(pin: String, length: Int): Boolean {
        val targetLen = if (length == 6) 6 else 4
        return pin.length == targetLen && pin.all { it.isDigit() }
    }

    fun canUseBiometrics(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val bm = context.getSystemService(BiometricManager::class.java) ?: return false
            val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.BIOMETRIC_STRONG
            } else {
                @Suppress("DEPRECATION")
                0
            }
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                bm.canAuthenticate(authenticators)
            } else {
                @Suppress("DEPRECATION")
                bm.canAuthenticate()
            }
            return result == BiometricManager.BIOMETRIC_SUCCESS
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        } else {
            false
        }
    }

    fun launchBiometricPrompt(
        context: Context,
        title: String = "Unlock Aether",
        subtitle: String = "Touch the fingerprint sensor",
        negativeButtonText: String = "Use Passcode",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ): CancellationSignal? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Fingerprint unlock requires Android 9 or newer")
            return null
        }
        val activity = context.findActivity()
        if (activity == null) {
            onError("Biometric prompt unavailable here")
            return null
        }
        if (!canUseBiometrics(context)) {
            onError("No fingerprint enrolled in Android Settings")
            return null
        }

        val cancellationSignal = CancellationSignal()
        val executor = ContextCompat.getMainExecutor(context)

        return runCatching {
            val builder = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton(negativeButtonText, executor) { _, _ -> }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.BIOMETRIC_STRONG
                )
            }

            builder.build().authenticate(
                cancellationSignal,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED &&
                            errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                        ) {
                            onError(errString?.toString() ?: "Biometric unlock failed")
                        }
                    }

                    override fun onAuthenticationFailed() {
                        onError("Fingerprint not recognized")
                    }
                }
            )
            cancellationSignal
        }.getOrElse { err ->
            onError(err.localizedMessage ?: "Biometric prompt error")
            null
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun ByteArray.toHexString(): String {
        val out = CharArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            out[i * 2] = hexChars[v ushr 4]
            out[i * 2 + 1] = hexChars[v and 0x0F]
        }
        return String(out)
    }
}
