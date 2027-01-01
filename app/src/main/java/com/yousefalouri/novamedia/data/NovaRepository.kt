package com.yousefalouri.novamedia.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val Context.settingsStore by preferencesDataStore(name = "nova_settings")

@Singleton
class NovaRepository @Inject constructor(
    private val mediaStateDao: MediaStateDao,
    private val sourceDao: SourceDao,
    @ApplicationContext private val context: Context,
) {
    val mediaStates: Flow<List<MediaStateEntity>> = mediaStateDao.observeAll()
    val sources: Flow<List<SourceEntity>> = sourceDao.observeAll()
    val isDarkTheme: Flow<Boolean> = context.settingsStore.data.map {
        it[booleanPreferencesKey("dark_theme")] ?: true
    }
    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsStore.edit { it[booleanPreferencesKey("dark_theme")] = enabled }
    }

    suspend fun toggleFavorite(contentId: String) {
        val old = mediaStateDao.get(contentId) ?: MediaStateEntity(contentId)
        mediaStateDao.put(old.copy(favorite = !old.favorite, updatedAt = System.currentTimeMillis()))
    }

    suspend fun toggleWatched(contentId: String) {
        val old = mediaStateDao.get(contentId) ?: MediaStateEntity(contentId)
        mediaStateDao.put(old.copy(watched = !old.watched, updatedAt = System.currentTimeMillis()))
    }

    suspend fun savePlayback(contentId: String, mediaUri: String, positionMs: Long, durationMs: Long) {
        val old = mediaStateDao.get(contentId) ?: MediaStateEntity(contentId)
        mediaStateDao.put(
            old.copy(
                positionMs = positionMs.coerceAtLeast(0),
                durationMs = durationMs.coerceAtLeast(0),
                mediaUri = mediaUri.takeIf { it.startsWith("content://", ignoreCase = true) },
                watched = durationMs > 0 && positionMs >= durationMs * 0.9,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun addSource(manifestUrl: String): SourceEntity = withContext(Dispatchers.IO) {
        val normalized = validateManifestUrl(manifestUrl)
        val connection = (URL(normalized).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = false
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            require(status in 200..299) { "Manifest request failed (HTTP $status)." }
            val bytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_MANIFEST_BYTES) { "Manifest is larger than 256 KB." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            val manifest = JSONObject(bytes.toString(Charsets.UTF_8))
            val id = manifest.optString("id").trim()
            val name = manifest.optString("name").trim()
            require(id.isNotBlank() && name.isNotBlank()) { "Manifest must include non-empty id and name fields." }
            require(id.length <= 200 && name.length <= 200) { "Manifest id or name is too long." }
            SourceEntity(id = id, name = name, manifestUrl = normalized).also { sourceDao.put(it) }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun setSourceEnabled(id: String, enabled: Boolean) = sourceDao.setEnabled(id, enabled)
    suspend fun removeSource(id: String) = sourceDao.delete(id)

    companion object {
        private const val MAX_MANIFEST_BYTES = 256 * 1024
    }
}
