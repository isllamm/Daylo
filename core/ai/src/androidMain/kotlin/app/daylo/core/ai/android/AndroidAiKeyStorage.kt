package app.daylo.core.ai.android

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import app.daylo.core.ai.AiKeyStorage
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Encrypts the Gemini API key using Android Keystore (AES-256-GCM) and stores only ciphertext
 * in private SharedPreferences outside DataStore and Daylo backups.
 */
internal class AndroidAiKeyStorage(context: Context) : AiKeyStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override suspend fun readKey(): String? = withContext(Dispatchers.IO) {
        val stored = prefs.getString(KEY_CIPHERTEXT, null) ?: return@withContext null
        val parts = stored.split(':', limit = 2)
        if (parts.size != 2) return@withContext null
        runCatching {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val key = existingKey() ?: return@runCatching null
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            }
            cipher.doFinal(cipherBytes).toString(Charsets.UTF_8)
        }.onFailure {
            prefs.edit().remove(KEY_CIPHERTEXT).apply()
        }.getOrNull()
    }

    override suspend fun writeKey(key: String) = withContext(Dispatchers.IO) {
        val secretKey = existingKey() ?: createKey()
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, secretKey)
        }
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val encrypted = Base64.encodeToString(cipher.doFinal(key.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        prefs.edit().putString(KEY_CIPHERTEXT, "$iv:$encrypted").commit()
        Unit
    }

    override suspend fun clearKey() = withContext(Dispatchers.IO) {
        prefs.edit().remove(KEY_CIPHERTEXT).commit()
        Unit
    }

    private fun existingKey(): SecretKey? {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return store.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun createKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "daylo_ai_secure"
        const val KEY_CIPHERTEXT = "gemini_api_key_enc"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "daylo_ai_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
    }
}
