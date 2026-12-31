package com.ronic7647.codingagent.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureApiKeyStore(context: Context) {

    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

    @Synchronized
    fun save(apiKey: String) {
        require(apiKey.isNotBlank()) { "API key cannot be blank" }
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        }
        val encrypted = cipher.doFinal(apiKey.toByteArray(Charsets.UTF_8))
        val combined = cipher.iv + encrypted
        preferences.edit()
            .putString(ENCRYPTED_KEY, Base64.encodeToString(combined, Base64.NO_WRAP))
            .apply()
    }

    @Synchronized
    fun load(): String? {
        val encoded = preferences.getString(ENCRYPTED_KEY, null) ?: return null
        return try {
            val combined = Base64.decode(encoded, Base64.DEFAULT)
            require(combined.size > GCM_IV_LENGTH_BYTES)
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(
                    Cipher.DECRYPT_MODE,
                    getOrCreateKey(),
                    GCMParameterSpec(GCM_TAG_LENGTH_BITS, combined.copyOfRange(0, GCM_IV_LENGTH_BYTES))
                )
            }
            val decrypted = cipher.doFinal(
                combined,
                GCM_IV_LENGTH_BYTES,
                combined.size - GCM_IV_LENGTH_BYTES
            )
            String(decrypted, Charsets.UTF_8)
        } catch (_: Exception) {
            preferences.edit().remove(ENCRYPTED_KEY).apply()
            null
        }
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(ENCRYPTED_KEY).apply()
        keyStore.deleteEntry(KEY_ALIAS)
    }

    private fun getOrCreateKey(): SecretKey {
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val PREFERENCES_NAME = "secure_api_key"
        private const val ENCRYPTED_KEY = "encrypted_api_key"
        private const val KEY_ALIAS = "deepseek_api_key"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128
    }
}
