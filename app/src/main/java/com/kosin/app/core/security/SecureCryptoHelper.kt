package com.kosin.app.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface PiiCipher {
    fun encrypt(plainText: String): String
    fun decrypt(storedValue: String): String
}

/**
 * Enkripsi & dekripsi AES-GCM yang dapat diuji langsung di JVM unit test maupun Android Keystore.
 */
object AesGcmCodec {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    const val ENCRYPTED_PREFIX = "enc_v1:"
    private const val IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    fun encrypt(secretKey: SecretKey, plainText: String): String {
        if (plainText.isBlank()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            ENCRYPTED_PREFIX + Base64.getEncoder().encodeToString(combined)
        } catch (_: Exception) {
            ""
        }
    }

    fun decrypt(secretKey: SecretKey, storedValue: String): String {
        if (storedValue.isBlank()) return ""
        if (!storedValue.startsWith(ENCRYPTED_PREFIX)) return storedValue
        return try {
            val payload = Base64.getDecoder().decode(storedValue.removePrefix(ENCRYPTED_PREFIX))
            if (payload.size <= IV_LENGTH_BYTES) return ""
            val iv = payload.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherBytes = payload.copyOfRange(IV_LENGTH_BYTES, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }
}

/**
 * Mengenkripsi data PII sensitif di penyimpanan lokal menggunakan AES-256-GCM
 * dengan kunci yang dikelola Android Keystore (API 26+).
 */
object AndroidKeystoreCipher : PiiCipher {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "kosin_pii_aes_key_v1"

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun encrypt(plainText: String): String {
        if (plainText.isBlank()) return ""
        return try {
            AesGcmCodec.encrypt(getOrCreateKey(), plainText)
        } catch (_: Exception) {
            ""
        }
    }

    override fun decrypt(storedValue: String): String {
        if (storedValue.isBlank()) return ""
        if (!storedValue.startsWith(AesGcmCodec.ENCRYPTED_PREFIX)) return storedValue
        return try {
            AesGcmCodec.decrypt(getOrCreateKey(), storedValue)
        } catch (_: Exception) {
            ""
        }
    }
}
