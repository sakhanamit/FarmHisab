package com.farm.hisab

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

sealed class BackupDecryptResult {
    data class Success(val plaintextJson: String) : BackupDecryptResult()
    data object InvalidPassword : BackupDecryptResult()
    data class InvalidFormat(val reason: String) : BackupDecryptResult()
}

/**
 * Pure-JVM AES-256-GCM encryption helper for FarmHisab JSON backups.
 * Derives a 256-bit AES key from a user passphrase using PBKDF2WithHmacSHA256
 * with a random 128-bit salt and 96-bit GCM IV. Avoids `org.json` and
 * `android.util.Base64` so it runs identically on Android (API 26+) and in
 * plain JVM unit tests.
 */
object BackupCrypto {
    private const val APP_NAME = "FarmHisab"
    private const val FORMAT_VERSION = 1
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"
    private const val DEFAULT_ITERATIONS = 120_000
    private const val MIN_ITERATIONS = 10_000
    private const val MAX_ITERATIONS = 1_000_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128
    const val MIN_PASSPHRASE_LENGTH = 6

    private val secureRandom = SecureRandom()

    private fun extractString(json: String, key: String): String? {
        val pattern = Regex(""""${Regex.escape(key)}"\s*:\s*"([^"]*)"""")
        return pattern.find(json)?.groupValues?.getOrNull(1)
    }

    private fun extractInt(json: String, key: String): Int? {
        val pattern = Regex(""""${Regex.escape(key)}"\s*:\s*(-?\d+)""")
        return pattern.find(json)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun extractBoolean(json: String, key: String): Boolean? {
        val pattern = Regex(""""${Regex.escape(key)}"\s*:\s*(true|false)""")
        return pattern.find(json)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull()
    }

    fun isEncryptedBackup(rawText: String): Boolean {
        val cleaned = rawText.trimStart('\uFEFF').trim()
        if (!cleaned.startsWith("{") || !cleaned.endsWith("}")) return false
        return extractString(cleaned, "app") == APP_NAME &&
            extractBoolean(cleaned, "encrypted") == true &&
            extractString(cleaned, "salt") != null &&
            extractString(cleaned, "iv") != null &&
            extractString(cleaned, "ciphertext") != null
    }

    fun encrypt(
        plaintextJson: String,
        passphrase: String,
        iterations: Int = DEFAULT_ITERATIONS
    ): String {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Backup password must be at least $MIN_PASSPHRASE_LENGTH characters"
        }
        require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) {
            "Invalid PBKDF2 iteration count"
        }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val keyBytes = deriveKey(passphrase, salt, iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            val keySpec = SecretKeySpec(keyBytes, "AES")
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
            val ciphertext = cipher.doFinal(plaintextJson.toByteArray(Charsets.UTF_8))
            val encoder = Base64.getEncoder()
            val saltB64 = encoder.encodeToString(salt)
            val ivB64 = encoder.encodeToString(iv)
            val cipherB64 = encoder.encodeToString(ciphertext)
            """
            {
              "app": "$APP_NAME",
              "encrypted": true,
              "formatVersion": $FORMAT_VERSION,
              "kdf": "$KDF_ALGORITHM",
              "iterations": $iterations,
              "cipher": "$CIPHER_ALGORITHM",
              "salt": "$saltB64",
              "iv": "$ivB64",
              "ciphertext": "$cipherB64"
            }
            """.trimIndent()
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decrypt(envelopeJson: String, passphrase: String): BackupDecryptResult {
        if (passphrase.isEmpty()) return BackupDecryptResult.InvalidPassword
        val cleaned = envelopeJson.trimStart('\uFEFF').trim()
        if (!cleaned.startsWith("{") || !cleaned.endsWith("}")) {
            return BackupDecryptResult.InvalidFormat("Backup file is not valid JSON")
        }

        if (extractString(cleaned, "app") != APP_NAME || extractBoolean(cleaned, "encrypted") != true) {
            return BackupDecryptResult.InvalidFormat("Not an encrypted FarmHisab backup")
        }
        val kdf = extractString(cleaned, "kdf")
        val cipherAlg = extractString(cleaned, "cipher")
        if (kdf != KDF_ALGORITHM || cipherAlg != CIPHER_ALGORITHM) {
            return BackupDecryptResult.InvalidFormat("Unsupported backup encryption format")
        }
        val iterations = extractInt(cleaned, "iterations") ?: -1
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) {
            return BackupDecryptResult.InvalidFormat("Invalid encryption parameters")
        }

        val saltB64 = extractString(cleaned, "salt")
            ?: return BackupDecryptResult.InvalidFormat("Missing encryption salt")
        val ivB64 = extractString(cleaned, "iv")
            ?: return BackupDecryptResult.InvalidFormat("Missing encryption IV")
        val cipherB64 = extractString(cleaned, "ciphertext")
            ?: return BackupDecryptResult.InvalidFormat("Missing encrypted payload")

        val decoder = Base64.getDecoder()
        val salt: ByteArray
        val iv: ByteArray
        val ciphertext: ByteArray
        try {
            salt = decoder.decode(saltB64)
            iv = decoder.decode(ivB64)
            ciphertext = decoder.decode(cipherB64)
        } catch (_: Exception) {
            return BackupDecryptResult.InvalidFormat("Corrupted encrypted backup data")
        }

        if (salt.size < 8 || iv.size != IV_BYTES || ciphertext.size < GCM_TAG_BITS / 8) {
            return BackupDecryptResult.InvalidFormat("Corrupted encrypted backup payload")
        }

        val keyBytes = deriveKey(passphrase, salt, iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            val keySpec = SecretKeySpec(keyBytes, "AES")
            cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = cipher.doFinal(ciphertext)
            BackupDecryptResult.Success(String(plaintext, Charsets.UTF_8))
        } catch (_: AEADBadTagException) {
            BackupDecryptResult.InvalidPassword
        } catch (_: Exception) {
            BackupDecryptResult.InvalidFormat("Unable to decrypt backup file")
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): ByteArray {
        val chars = passphrase.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
