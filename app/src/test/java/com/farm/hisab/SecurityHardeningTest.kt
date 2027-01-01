package com.farm.hisab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {

    @Test
    fun backupCrypto_encryptAndDecryptRoundTrip_preservesUnicodePayload() {
        val payload = """{"app":"FarmHisab","workers":[{"name":"रामेश्वर","phone":"9876543210"}]}"""
        val password = "FarmPassword123!"

        val encrypted = BackupCrypto.encrypt(payload, password, iterations = 10_000)

        assertTrue(BackupCrypto.isEncryptedBackup(encrypted))
        assertFalse(encrypted.contains("रामेश्वर"))
        assertFalse(encrypted.contains("9876543210"))

        val decrypted = BackupCrypto.decrypt(encrypted, password)
        assertTrue(decrypted is BackupDecryptResult.Success)
        assertEquals(payload, (decrypted as BackupDecryptResult.Success).plaintextJson)
    }

    @Test
    fun backupCrypto_usesRandomSaltAndIvPerEncryption() {
        val payload = """{"app":"FarmHisab","data":"same"}"""
        val password = "StrongPassword!"

        val first = BackupCrypto.encrypt(payload, password, iterations = 10_000)
        val second = BackupCrypto.encrypt(payload, password, iterations = 10_000)

        assertNotEquals(first, second)
    }

    @Test
    fun backupCrypto_rejectsWrongPasswordAndTamperedCiphertext() {
        val payload = """{"app":"FarmHisab","value":42}"""
        val encrypted = BackupCrypto.encrypt(payload, "CorrectPass1", iterations = 10_000)

        assertTrue(BackupCrypto.decrypt(encrypted, "WrongPass1") is BackupDecryptResult.InvalidPassword)

        val tampered = encrypted.replace(
            Regex(""""ciphertext"\s*:\s*"([A-Za-z0-9+/=]+)""""),
        ) { match ->
            val raw = match.groupValues[1]
            val flipped = if (raw[0] == 'A') 'B' else 'A'
            """"ciphertext": "$flipped${raw.substring(1)}""""
        }
        assertTrue(BackupCrypto.decrypt(tampered, "CorrectPass1") is BackupDecryptResult.InvalidPassword)
    }

    @Test
    fun backupCrypto_detectsLegacyPlaintextBackupAsUnencrypted() {
        val legacy = """{"app":"FarmHisab","version":"4.7","workers":[]}"""
        assertFalse(BackupCrypto.isEncryptedBackup(legacy))
        assertTrue(BackupCrypto.decrypt(legacy, "AnyPass123") is BackupDecryptResult.InvalidFormat)
    }

    @Test(expected = IllegalArgumentException::class)
    fun backupCrypto_rejectsShortPassphrase() {
        BackupCrypto.encrypt("""{"app":"FarmHisab"}""", "12345", iterations = 10_000)
    }

    @Test
    fun pinHasher_validatesAndVerifiesWithSaltedHash() {
        assertTrue(PinHasher.isValidPin("1234"))
        assertFalse(PinHasher.isValidPin("123"))
        assertFalse(PinHasher.isValidPin("12ab"))
        assertFalse(PinHasher.isValidPin("12345"))

        val (salt1, hash1) = PinHasher.hashPin("4826")
        val (_, hash2) = PinHasher.hashPin("4826")

        assertNotEquals(hash1, hash2)
        assertTrue(PinHasher.verifyPin("4826", salt1, hash1))
        assertFalse(PinHasher.verifyPin("4827", salt1, hash1))
        assertFalse(PinHasher.verifyPin("bad", salt1, hash1))
    }

    @Test
    fun pinLockoutPolicy_locksOutAfterMaxAttemptsAndExpiresCleanly() {
        val t0 = 100_000L
        var attempts = 0
        var lockedUntil = 0L

        repeat(PinLockoutPolicy.MAX_FAILED_ATTEMPTS - 1) {
            val (nextA, nextL) = PinLockoutPolicy.nextStateAfterFailure(attempts, t0)
            attempts = nextA
            lockedUntil = nextL
            assertEquals(0L, lockedUntil)
        }

        val (resetAttempts, nextLockedUntil) = PinLockoutPolicy.nextStateAfterFailure(attempts, t0)
        assertEquals(0, resetAttempts)
        assertEquals(t0 + PinLockoutPolicy.LOCKOUT_DURATION_MS, nextLockedUntil)
        assertEquals(30, PinLockoutPolicy.remainingLockoutSeconds(nextLockedUntil, t0))
        assertEquals(1, PinLockoutPolicy.remainingLockoutSeconds(nextLockedUntil, nextLockedUntil - 100L))
        assertEquals(0, PinLockoutPolicy.remainingLockoutSeconds(nextLockedUntil, nextLockedUntil))
    }
}
