package com.yousefalouri.novamedia.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Singleton
class NovaRepository @Inject constructor(
    private val mediaStateDao: MediaStateDao,
    private val sourceDao: SourceDao,
    private val customListDao: CustomListDao,
    private val recentSearchDao: RecentSearchDao,
    private val tokenStore: SecureTokenStore,
    @ApplicationContext private val context: Context,
) {
    val mediaStates: Flow<List<MediaStateEntity>> = mediaStateDao.observeAll()
    val sources: Flow<List<SourceEntity>> = sourceDao.observeAll()
    val customLists: Flow<List<CustomListEntity>> = customListDao.observeLists()
    val recentSearches: Flow<List<RecentSearchEntity>> = recentSearchDao.observeRecent()
    val tmdbToken: Flow<String?> = tokenStore.tmdbToken
    val isDarkTheme: Flow<Boolean> = context.settingsStore.data.map {
        it[booleanPreferencesKey("dark_theme")] ?: true
    }
    val appLanguage: Flow<String> = context.settingsStore.data.map {
        it[stringPreferencesKey("app_language")] ?: "en"
    }
    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsStore.edit { it[booleanPreferencesKey("dark_theme")] = enabled }
    }
    suspend fun setAppLanguage(languageTag: String) {
        val normalized = languageTag.lowercase().let { if (it == "ar") "ar" else "en" }
        context.settingsStore.edit { it[stringPreferencesKey("app_language")] = normalized }
    }

    suspend fun saveTmdbToken(token: String) = tokenStore.saveTmdbToken(token)

    suspend fun toggleFavorite(contentId: String) {
        val old = mediaStateDao.get(contentId) ?: MediaStateEntity(contentId)
        mediaStateDao.put(old.copy(favorite = !old.favorite, updatedAt = System.currentTimeMillis()))
    }

    suspend fun toggleWatched(contentId: String) {
        val old = mediaStateDao.get(contentId) ?: MediaStateEntity(contentId)
        mediaStateDao.put(old.copy(watched = !old.watched, updatedAt = System.currentTimeMillis()))
    }

    suspend fun savePlayback(contentId: String, mediaUri: String, positionMs: Long, durationMs: Long) {
        val secureUri = mediaUri.takeIf {
            it.startsWith("content://", ignoreCase = true) ||
                it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }
        if (secureUri != null) {
            tokenStore.savePlaybackUri(contentId, secureUri)
        } else {
            tokenStore.clearPlaybackUri(contentId)
        }
        val old = mediaStateDao.get(contentId) ?: MediaStateEntity(contentId)
        mediaStateDao.put(
            old.copy(
                positionMs = PlaybackProgressPolicy.normalizedPosition(positionMs),
                durationMs = PlaybackProgressPolicy.normalizedDuration(durationMs),
                mediaUri = mediaUri.takeIf { it.startsWith("content://", ignoreCase = true) },
                watched = PlaybackProgressPolicy.isWatched(positionMs, durationMs),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun storedPlaybackUri(contentId: String): String? =
        tokenStore.playbackUri(contentId) ?: mediaStateDao.get(contentId)?.mediaUri

    suspend fun clearPlaybackHistory(contentId: String) {
        tokenStore.clearPlaybackUri(contentId)
        mediaStateDao.clearPlayback(contentId)
    }

    suspend fun addSource(manifestUrl: String): SourceEntity {
        val normalized = validateManifestUrl(manifestUrl)
        val source = withContext(Dispatchers.IO) { fetchManifest(normalized) }
        tokenStore.saveSourceManifestUrl(source.id, normalized)
        sourceDao.put(source)
        source
    }

    suspend fun refreshSource(id: String): SourceEntity {
        val existing = requireNotNull(sourceDao.get(id)) { "Source no longer exists." }
        return try {
            val manifestUrl = tokenStore.sourceManifestUrl(id) ?: existing.manifestUrl
            val updated = withContext(Dispatchers.IO) { fetchManifest(manifestUrl) }.also {
                require(it.id == id) { "Manifest identity changed; remove and add this source again." }
            }
                .copy(enabled = existing.enabled)
            tokenStore.saveSourceManifestUrl(id, manifestUrl)
            sourceDao.put(updated)
            updated
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            sourceDao.updateStatus(
                id = id,
                status = "ERROR",
                checkedAt = System.currentTimeMillis(),
                lastError = error.message ?: "Manifest refresh failed.",
            )
            throw error
        }
    }

    private fun fetchManifest(url: String): SourceEntity {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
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
            return SourceEntity(
                id = id,
                name = name,
                manifestUrl = safeManifestDisplayUrl(url),
                checkedAt = System.currentTimeMillis(),
                description = manifest.optString("description", "").take(1_000),
                version = manifest.optString("version", "").take(100),
                status = "CONNECTED",
            )
        } finally {
            connection.disconnect()
        }
    }

    suspend fun createList(name: String): String {
        val normalized = name.trim()
        require(normalized.isNotEmpty() && normalized.length <= 80) { "List name must be between 1 and 80 characters." }
        val id = UUID.randomUUID().toString()
        customListDao.createList(CustomListEntity(id, normalized))
        return id
    }

    suspend fun renameList(id: String, name: String) {
        val normalized = name.trim()
        require(normalized.isNotEmpty() && normalized.length <= 80) { "List name must be between 1 and 80 characters." }
        customListDao.renameList(id, normalized)
    }

    suspend fun removeList(id: String) = customListDao.deleteList(id)
    fun listItems(id: String): Flow<List<CustomListItemEntity>> = customListDao.observeItems(id)
    suspend fun addToList(listId: String, item: MediaItem) {
        customListDao.addItem(
            CustomListItemEntity(
                listId = listId,
                contentId = item.id,
                title = item.title,
                year = item.year,
                kindName = item.kind.name,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
            ),
        )
    }
    suspend fun removeFromList(listId: String, contentId: String) = customListDao.removeItem(listId, contentId)

    suspend fun saveRecentSearch(query: String) {
        val normalized = query.trim().take(120)
        if (normalized.isNotEmpty()) recentSearchDao.save(RecentSearchEntity(normalized))
    }
    suspend fun deleteRecentSearch(query: String) = recentSearchDao.delete(query)
    suspend fun clearRecentSearches() = recentSearchDao.clear()

    suspend fun setSourceEnabled(id: String, enabled: Boolean) = sourceDao.setEnabled(id, enabled)
    suspend fun removeSource(id: String) {
        sourceDao.delete(id)
        tokenStore.clearSourceManifestUrl(id)
    }

    companion object {
        private const val MAX_MANIFEST_BYTES = 256 * 1024
    }
}
