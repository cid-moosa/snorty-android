package com.example.snorty.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and decrypts Wi-Fi passphrases at rest using AES-256-GCM keys stored in AndroidKeyStore.
 * Fails closed on encryption errors instead of silently persisting plaintext.
 */
object KeystoreCipher {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "snorty_vault_passphrase_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "enc:v1:"
    private const val GCM_TAG_BITS = 128

    fun isEncrypted(storedValue: String?): Boolean =
        !storedValue.isNullOrEmpty() && storedValue.startsWith(PREFIX)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    /**
     * Encrypts [plainText] using AES-256-GCM via AndroidKeyStore.
     * Throws [IllegalStateException] if AndroidKeyStore is unavailable or encryption fails,
     * so callers never silently persist plaintext credentials.
     */
    fun encrypt(plainText: String?): String? {
        if (plainText.isNullOrEmpty()) return plainText
        if (plainText.startsWith(PREFIX)) return plainText
        return try {
            val key = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            "$PREFIX$ivB64:$ctB64"
        } catch (e: Throwable) {
            throw IllegalStateException("AndroidKeyStore encryption failed; refusing to store plaintext passphrase.", e)
        }
    }

    /**
     * Decrypts a stored passphrase. Unprefixed legacy entries are returned as-is for migration.
     */
    fun decrypt(storedValue: String?): String? {
        if (storedValue.isNullOrEmpty()) return storedValue
        if (!storedValue.startsWith(PREFIX)) return storedValue
        val payload = storedValue.removePrefix(PREFIX)
        val parts = payload.split(":", limit = 2)
        if (parts.size != 2) return null
        return try {
            val key = getOrCreateKey()
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }
}
