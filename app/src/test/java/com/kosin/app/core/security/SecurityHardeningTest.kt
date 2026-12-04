package com.kosin.app.core.security

import com.kosin.app.core.util.PasswordValidator
import com.kosin.app.data.local.LockoutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator

class SecurityHardeningTest {

    private fun generateTestAesKey() = KeyGenerator.getInstance("AES").apply {
        init(256)
    }.generateKey()

    @Test
    fun `aes gcm codec encrypts and decrypts pii with unique iv`() {
        val key = generateTestAesKey()
        val nik = "3577012811010001"

        val cipher1 = AesGcmCodec.encrypt(key, nik)
        val cipher2 = AesGcmCodec.encrypt(key, nik)

        assertTrue(cipher1.startsWith(AesGcmCodec.ENCRYPTED_PREFIX))
        assertTrue(cipher2.startsWith(AesGcmCodec.ENCRYPTED_PREFIX))
        assertFalse(cipher1.contains(nik))
        assertNotEquals(cipher1, cipher2)
        assertEquals(nik, AesGcmCodec.decrypt(key, cipher1))
        assertEquals(nik, AesGcmCodec.decrypt(key, cipher2))
    }

    @Test
    fun `aes gcm codec rejects tampered ciphertext`() {
        val key = generateTestAesKey()
        val wrongKey = generateTestAesKey()
        val encrypted = AesGcmCodec.encrypt(key, "1234567890")

        assertEquals("", AesGcmCodec.decrypt(wrongKey, encrypted))
        assertEquals("", AesGcmCodec.decrypt(key, AesGcmCodec.ENCRYPTED_PREFIX + "invalid_base64!!"))
        assertEquals("", AesGcmCodec.encrypt(key, "   "))
    }

    @Test
    fun `password validator enforces full complexity rules`() {
        assertFalse(PasswordValidator.validate("123456").isValid)
        assertFalse(PasswordValidator.validate("abcdefg1").isValid)
        assertFalse(PasswordValidator.validate("Abcdefgh").isValid)
        assertFalse(PasswordValidator.validate("Abcdefg1").isValid)
        assertTrue(PasswordValidator.validate("Aman123!").isValid)
    }

    @Test
    fun `lockout remaining minutes rounds up safely`() {
        assertEquals(1L, LockoutInfo(isLocked = true, remainingMillis = 1L, failedAttempts = 5).remainingMinutes)
        assertEquals(1L, LockoutInfo(isLocked = true, remainingMillis = 60_000L, failedAttempts = 5).remainingMinutes)
        assertEquals(2L, LockoutInfo(isLocked = true, remainingMillis = 60_001L, failedAttempts = 5).remainingMinutes)
        assertEquals(5L, LockoutInfo(isLocked = true, remainingMillis = 300_000L, failedAttempts = 5).remainingMinutes)
    }

    @Test
    fun `auth security exceptions expose user safe messages`() {
        assertTrue(AuthSecurityException.NetworkUnavailable.message!!.contains("koneksi", ignoreCase = true))
        assertTrue(AuthSecurityException.ServerRateLimited.message!!.contains("tunggu", ignoreCase = true))
        val suspended = AuthSecurityException.DeviceSuspended(5)
        assertFalse(suspended.message!!.contains("demo", ignoreCase = true))
        val emailNotVerified = AuthSecurityException.EmailNotVerified("pengguna@example.com")
        assertEquals("pengguna@example.com", emailNotVerified.email)
        assertTrue(emailNotVerified.message!!.contains("verifikasi", ignoreCase = true))
        val pendingCheck = AuthSecurityException.EmailVerificationPendingCheck()
        assertTrue(pendingCheck.message.contains("verifikasi", ignoreCase = true))
    }
}
