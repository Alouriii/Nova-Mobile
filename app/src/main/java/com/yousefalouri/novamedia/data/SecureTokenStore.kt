package com.yousefalouri.novamedia.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.security.MessageDigest
import java.net.URI
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal val Context.settingsStore by preferencesDataStore(name = "nova_settings")

@Singleton
class SecureTokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val tmdbToken: Flow<String?> = context.settingsStore.data.map { preferences ->
        preferences[TOKEN_KEY]?.let(::decrypt)
    }

    suspend fun saveTmdbToken(token: String) {
        val normalized = token.trim()
        require(normalized.isEmpty() || normalized.length <= 4_096) { "Access token is too long." }
        val encrypted = if (normalized.isEmpty()) null else withContext(Dispatchers.IO) { encrypt(normalized) }
        context.settingsStore.edit { preferences ->
            if (encrypted == null) preferences.remove(TOKEN_KEY)
            else preferences[TOKEN_KEY] = encrypted
        }
    }

    suspend fun savePlaybackUri(contentId: String, uri: String) {
        require(uri.length <= MAX_STORED_URI_LENGTH) { "Playback URL is too long to store." }
        val parsed = URI(uri)
        require(parsed.scheme in setOf("content", "http", "https")) { "Only content and HTTP(S) playback URLs can be saved." }
        if (parsed.scheme != "content") {
            require(!parsed.host.isNullOrBlank() && parsed.userInfo == null) {
                "Playback URL must have a valid host and no embedded credentials."
            }
        }
        val key = playbackKey(contentId)
        val previous = context.settingsStore.data.map { it[key] }.first()
        if (previous?.let(::decrypt) == uri) return
        val encrypted = withContext(Dispatchers.IO) { encrypt(uri) }
        context.settingsStore.edit { it[key] = encrypted }
    }

    suspend fun playbackUri(contentId: String): String? =
        context.settingsStore.data.map { it[playbackKey(contentId)] }.first()?.let(::decrypt)

    suspend fun clearPlaybackUri(contentId: String) {
        context.settingsStore.edit { it.remove(playbackKey(contentId)) }
    }

    suspend fun saveSourceManifestUrl(sourceId: String, url: String) {
        val encrypted = withContext(Dispatchers.IO) { encrypt(url) }
        context.settingsStore.edit { it[sourceUrlKey(sourceId)] = encrypted }
    }

    suspend fun sourceManifestUrl(sourceId: String): String? =
        context.settingsStore.data.map { it[sourceUrlKey(sourceId)] }.first()?.let(::decrypt)

    suspend fun clearSourceManifestUrl(sourceId: String) {
        context.settingsStore.edit { it.remove(sourceUrlKey(sourceId)) }
    }

    private fun playbackKey(contentId: String) = hashedKey("playback_uri_", contentId)
    private fun sourceUrlKey(sourceId: String) = hashedKey("source_url_", sourceId)

    private fun hashedKey(prefix: String, value: String) = stringPreferencesKey(
        prefix + MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) },
    )

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val payload = Base64.decode(encoded, Base64.NO_WRAP)
        require(payload.size > IV_LENGTH) { "Stored metadata token is invalid." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(128, payload.copyOfRange(0, IV_LENGTH)),
        )
        return cipher.doFinal(payload.copyOfRange(IV_LENGTH, payload.size)).toString(Charsets.UTF_8)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            generateKey()
        }
    }

    private companion object {
        val TOKEN_KEY = stringPreferencesKey("tmdb_access_token_encrypted")
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "nova-media-tmdb-token"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val MAX_STORED_URI_LENGTH = 8_192
    }
}
