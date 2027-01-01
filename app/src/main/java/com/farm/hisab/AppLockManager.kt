package com.farm.hisab

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure-JVM salted PBKDF2 PIN hashing helper with constant-time comparison.
 */
internal object PinHasher {
    const val PIN_LENGTH = 4
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private val secureRandom = SecureRandom()

    fun isValidPin(pin: String): Boolean {
        return pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }
    }

    fun hashPin(pin: String): Pair<String, String> {
        require(isValidPin(pin)) { "PIN must be $PIN_LENGTH digits" }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        val encoder = Base64.getEncoder()
        return encoder.encodeToString(salt) to encoder.encodeToString(hash)
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (!isValidPin(pin)) return false
        return try {
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(saltBase64)
            val expected = decoder.decode(expectedHashBase64)
            val computed = pbkdf2(pin, salt)
            try {
                MessageDigest.isEqual(computed, expected)
            } finally {
                computed.fill(0)
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}

/**
 * Pure-JVM brute-force lockout policy for PIN attempts.
 */
internal object PinLockoutPolicy {
    const val MAX_FAILED_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MS = 30_000L

    fun remainingLockoutSeconds(lockedUntilMs: Long, nowMs: Long): Int {
        val diff = lockedUntilMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 999L) / 1_000L).toInt()
    }

    fun nextStateAfterFailure(failedAttempts: Int, nowMs: Long): Pair<Int, Long> {
        val nextAttempts = failedAttempts + 1
        return if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
            0 to (nowMs + LOCKOUT_DURATION_MS)
        } else {
            nextAttempts to 0L
        }
    }
}

sealed class PinVerifyResult {
    data object Success : PinVerifyResult()
    data class WrongPin(val remainingAttempts: Int) : PinVerifyResult()
    data class LockedOut(val remainingSeconds: Int) : PinVerifyResult()
}

/**
 * Manages optional device-local PIN and biometric app lock.
 * Security preferences live in `farmhisab_security_prefs.xml`, which is intentionally
 * excluded from Android Auto Backup allowlists so restored backups on a new phone
 * never carry over a stale PIN lock.
 */
object AppLockManager {
    private const val SECURITY_PREFS = "farmhisab_security_prefs"
    private const val KEY_LOCK_ENABLED = "app_lock_enabled"
    private const val KEY_BIOMETRIC_ENABLED = "app_lock_biometric_enabled"
    private const val KEY_PIN_SALT = "app_lock_pin_salt"
    private const val KEY_PIN_HASH = "app_lock_pin_hash"
    private const val KEY_FAILED_ATTEMPTS = "app_lock_failed_attempts"
    private const val KEY_LOCKED_UNTIL_MS = "app_lock_locked_until_ms"
    private const val KEY_LAST_BACKGROUND_MS = "app_lock_last_bg_ms"

    const val AUTO_LOCK_GRACE_MS = 30_000L

    private fun prefs(context: Context) =
        context.getSharedPreferences(SECURITY_PREFS, Context.MODE_PRIVATE)

    fun isLockEnabled(context: Context): Boolean {
        val p = prefs(context)
        return p.getBoolean(KEY_LOCK_ENABLED, false) &&
            !p.getString(KEY_PIN_SALT, null).isNullOrBlank() &&
            !p.getString(KEY_PIN_HASH, null).isNullOrBlank()
    }

    fun isBiometricEnabled(context: Context): Boolean {
        return isLockEnabled(context) &&
            prefs(context).getBoolean(KEY_BIOMETRIC_ENABLED, false) &&
            canUseBiometric(context)
    }

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun setPinAndEnable(context: Context, pin: String) {
        val (salt, hash) = PinHasher.hashPin(pin)
        prefs(context).edit()
            .putBoolean(KEY_LOCK_ENABLED, true)
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKED_UNTIL_MS, 0L)
            .apply()
    }

    fun disableLock(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKED_UNTIL_MS, 0L)
            .apply()
    }

    fun remainingLockoutSeconds(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val lockedUntil = prefs(context).getLong(KEY_LOCKED_UNTIL_MS, 0L)
        return PinLockoutPolicy.remainingLockoutSeconds(lockedUntil, nowMs)
    }

    fun verifyPin(context: Context, pin: String, nowMs: Long = System.currentTimeMillis()): PinVerifyResult {
        val p = prefs(context)
        val remaining = PinLockoutPolicy.remainingLockoutSeconds(p.getLong(KEY_LOCKED_UNTIL_MS, 0L), nowMs)
        if (remaining > 0) {
            return PinVerifyResult.LockedOut(remaining)
        }
        val salt = p.getString(KEY_PIN_SALT, null)
        val hash = p.getString(KEY_PIN_HASH, null)
        if (salt.isNullOrBlank() || hash.isNullOrBlank()) {
            return PinVerifyResult.Success
        }
        if (PinHasher.verifyPin(pin, salt, hash)) {
            p.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKED_UNTIL_MS, 0L)
                .apply()
            return PinVerifyResult.Success
        }
        val (nextAttempts, nextLockedUntil) = PinLockoutPolicy.nextStateAfterFailure(
            p.getInt(KEY_FAILED_ATTEMPTS, 0),
            nowMs
        )
        p.edit()
            .putInt(KEY_FAILED_ATTEMPTS, nextAttempts)
            .putLong(KEY_LOCKED_UNTIL_MS, nextLockedUntil)
            .apply()
        return if (nextLockedUntil > nowMs) {
            PinVerifyResult.LockedOut(PinLockoutPolicy.remainingLockoutSeconds(nextLockedUntil, nowMs))
        } else {
            PinVerifyResult.WrongPin((PinLockoutPolicy.MAX_FAILED_ATTEMPTS - nextAttempts).coerceAtLeast(1))
        }
    }

    fun recordBackgroundTimestamp(context: Context, nowMs: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong(KEY_LAST_BACKGROUND_MS, nowMs).apply()
    }

    fun shouldRelockOnForeground(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isLockEnabled(context)) return false
        val lastBg = prefs(context).getLong(KEY_LAST_BACKGROUND_MS, 0L)
        if (lastBg <= 0L) return false
        return (nowMs - lastBg) >= AUTO_LOCK_GRACE_MS
    }

    fun clearBackgroundTimestamp(context: Context) {
        prefs(context).edit().remove(KEY_LAST_BACKGROUND_MS).apply()
    }

    fun canUseBiometric(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val bm = context.getSystemService(BiometricManager::class.java) ?: return false
                val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                } else {
                    @Suppress("DEPRECATION")
                    return context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) ||
                        context.packageManager.hasSystemFeature(PackageManager.FEATURE_FACE)
                }
                bm.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
            } else {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun promptBiometric(
        context: Context,
        title: String = "Unlock FarmHisab",
        subtitle: String = "Verify your identity to continue",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ): CancellationSignal? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !canUseBiometric(context)) {
            onError("Biometric unlock is unavailable on this device")
            return null
        }
        val executor = ContextCompat.getMainExecutor(context)
        val cancellationSignal = CancellationSignal()
        return try {
            val builder = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton("Use PIN", executor) { _, _ -> }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
            }
            val prompt = builder.build()
            prompt.authenticate(
                cancellationSignal,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        super.onAuthenticationSucceeded(result)
                        prefs(context).edit()
                            .putInt(KEY_FAILED_ATTEMPTS, 0)
                            .putLong(KEY_LOCKED_UNTIL_MS, 0L)
                            .apply()
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        super.onAuthenticationError(errorCode, errString)
                        if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.BIOMETRIC_ERROR_NEGATIVE_BUTTON &&
                            errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        ) {
                            onError(errString?.toString() ?: "Biometric authentication failed")
                        }
                    }

                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                        onError("Biometric not recognized. Try again or use PIN.")
                    }
                }
            )
            cancellationSignal
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Biometric prompt unavailable")
            null
        }
    }
}
