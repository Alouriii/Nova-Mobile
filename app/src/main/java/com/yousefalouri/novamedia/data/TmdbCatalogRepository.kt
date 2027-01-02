package com.yousefalouri.novamedia.data

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class CatalogPage(
    val items: List<MediaItem>,
    val page: Int,
    val totalPages: Int,
    val fromCache: Boolean = false,
)

data class SeasonInfo(
    val number: Int,
    val name: String,
    val episodeCount: Int,
)

data class MediaDetails(
    val item: MediaItem,
    val seasons: List<SeasonInfo> = emptyList(),
)

data class EpisodeInfo(
    val id: String,
    val name: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val overview: String,
    val stillUrl: String?,
    val runtimeMinutes: Int?,
)

interface CatalogRepository {
    suspend fun trending(page: Int = 1): CatalogPage
    suspend fun popularMovies(page: Int = 1): CatalogPage
    suspend fun topRatedMovies(page: Int = 1): CatalogPage
    suspend fun popularSeries(page: Int = 1): CatalogPage
    suspend fun search(query: String, page: Int = 1): CatalogPage
    suspend fun details(item: MediaItem): MediaDetails
    suspend fun episodes(seriesId: Int, seasonNumber: Int): List<EpisodeInfo>
}

class MetadataProviderNotConfigured : IllegalStateException(
    "Set a TMDB API Read Access Token in Settings to use real catalog data.",
)

@Singleton
class TmdbCatalogRepository @Inject constructor(
    private val cacheDao: CatalogCacheDao,
    private val tokenStore: SecureTokenStore,
) : CatalogRepository {
    override suspend fun trending(page: Int) =
        catalog("/trending/all/week", page, "trending") { response -> parseResults(response) }

    override suspend fun popularMovies(page: Int) =
        catalog("/movie/popular", page, "movies") { response -> parseResults(response, kind = MediaKind.MOVIE) }

    override suspend fun topRatedMovies(page: Int) =
        catalog("/movie/top_rated", page, "top-movies") { response -> parseResults(response, kind = MediaKind.MOVIE) }

    override suspend fun popularSeries(page: Int) =
        catalog("/tv/popular", page, "series") { response -> parseResults(response, kind = MediaKind.SERIES) }

    override suspend fun search(query: String, page: Int): CatalogPage {
        require(query.isNotBlank()) { "Search query must not be blank." }
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        return catalog("/search/multi?query=$encoded&include_adult=false", page, "search:${query.trim().lowercase()}") {
                response -> parseResults(response)
        }
    }

    override suspend fun details(item: MediaItem): MediaDetails {
        val id = item.providerId ?: item.id.substringAfterLast('_').toIntOrNull()
            ?: throw IllegalArgumentException("This title does not have a TMDB identifier.")
        val kind = item.kind
        val endpoint = if (kind == MediaKind.MOVIE) "/movie/$id" else "/tv/$id"
        val response = requestCached(
            withQuery(endpoint, "append_to_response=images"),
            "details:${kind.name}:$id",
        )
        val obj = JSONObject(response.json)
        val updated = mapItem(obj, kind)
        val seasons = if (kind == MediaKind.SERIES) {
            obj.optJSONArray("seasons").toSeasonInfo()
        } else emptyList()
        return MediaDetails(updated, seasons)
    }

    override suspend fun episodes(seriesId: Int, seasonNumber: Int): List<EpisodeInfo> {
        require(seasonNumber >= 0) { "Season number must not be negative." }
        val response = requestCached(
            withQuery("/tv/$seriesId/season/$seasonNumber"),
            "season:$seriesId:$seasonNumber",
        )
        return JSONObject(response.json).optJSONArray("episodes").asList().map { episode ->
            EpisodeInfo(
                id = "tmdb:tv:$seriesId:$seasonNumber:${episode.optInt("episode_number")}",
                name = episode.optString("name", "").ifBlank { "Episode ${episode.optInt("episode_number")}" },
                seasonNumber = episode.optInt("season_number", seasonNumber),
                episodeNumber = episode.optInt("episode_number"),
                overview = episode.optString("overview", ""),
                stillUrl = imageUrl(episode.optString("still_path", "")),
                runtimeMinutes = episode.takeIf { it.has("runtime") && !it.isNull("runtime") }?.optInt("runtime"),
            )
        }
    }

    private suspend fun catalog(
        endpoint: String,
        page: Int,
        cacheNamespace: String,
        parse: (JSONObject) -> List<MediaItem>,
    ): CatalogPage {
        require(page >= 1) { "Page number must be positive." }
        val cachedResponse = requestCached(withQuery(endpoint, "page=$page"), "$cacheNamespace:$page")
        val response = JSONObject(cachedResponse.json)
        return CatalogPage(
            items = parse(response),
            page = response.optInt("page", page),
            totalPages = response.optInt("total_pages", 1).coerceAtLeast(1),
            fromCache = cachedResponse.fromCache,
        )
    }

    private data class CachedResponse(val json: String, val fromCache: Boolean)

    private suspend fun requestCached(endpoint: String, key: String): CachedResponse {
        val language = Locale.getDefault().toLanguageTag()
        val localizedEndpoint = withQuery(endpoint, "language=${URLEncoder.encode(language, Charsets.UTF_8.name())}")
        val localizedKey = "$key:$language"
        val raw = try {
            withContext(Dispatchers.IO) {
                val token = tokenStore.tmdbToken.first()?.takeIf(String::isNotBlank)
                    ?: throw MetadataProviderNotConfigured()
                val url = URL("https://api.themoviedb.org/3$localizedEndpoint")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 12_000
                    instanceFollowRedirects = false
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val code = connection.responseCode
                    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                    val body = stream?.use(::readBounded)?.toString(Charsets.UTF_8).orEmpty()
                    if (code !in 200..299) {
                        val detail = runCatching { JSONObject(body).optString("status_message") }.getOrNull()
                            ?.takeIf(String::isNotBlank)
                        throw IllegalStateException(detail ?: "TMDB request failed (HTTP $code).")
                    }
                    body
                } finally {
                    connection.disconnect()
                }
            }
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            val cached = cacheDao.get(localizedKey)
            if (cached != null) {
                return CachedResponse(cached.responseJson, fromCache = true)
            }
            throw error
        }
        cacheDao.put(CatalogCacheEntity(cacheKey = localizedKey, responseJson = raw))
        return CachedResponse(raw, fromCache = false)
    }

    private fun withQuery(endpoint: String, parameters: String): String {
        if (parameters.isBlank()) return endpoint
        return endpoint + if (endpoint.contains('?')) "&$parameters" else "?$parameters"
    }

    private fun readBounded(input: java.io.InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= MAX_RESPONSE_BYTES) { "TMDB response exceeded the size limit." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun parseResults(response: JSONObject, kind: MediaKind? = null): List<MediaItem> =
        response.optJSONArray("results").asList().mapNotNull { result ->
            val resolvedKind = kind ?: when (result.optString("media_type")) {
                "movie" -> MediaKind.MOVIE
                "tv" -> MediaKind.SERIES
                else -> return@mapNotNull null
            }
            mapItem(result, resolvedKind)
        }

    private fun mapItem(obj: JSONObject, kind: MediaKind): MediaItem {
        val title = obj.optString(if (kind == MediaKind.MOVIE) "title" else "name", "").ifBlank {
            "Untitled"
        }
        val date = obj.optString(if (kind == MediaKind.MOVIE) "release_date" else "first_air_date", "")
        val runtime = when (kind) {
            MediaKind.MOVIE -> obj.optInt("runtime").takeIf { it > 0 }?.let { "${it / 60}h ${it % 60}m" }
            MediaKind.SERIES -> obj.optJSONArray("episode_run_time")
                ?.takeIf { it.length() > 0 }?.optInt(0)?.takeIf { it > 0 }?.let { "$it min / ep" }
        }
        val genres = obj.optJSONArray("genres")?.asList()?.mapNotNull {
            it.optString("name").takeIf(String::isNotBlank)
        } ?: obj.optJSONArray("genre_ids")?.asList()?.mapNotNull {
            genreName(it.optInt("id"))
        }.orEmpty()
        val providerId = obj.optInt("id").takeIf { it > 0 }
        val mediaType = if (kind == MediaKind.MOVIE) "movie" else "tv"
        return MediaItem(
            id = "tmdb_${mediaType}_${providerId ?: title.hashCode()}",
            title = title,
            year = date.take(4).toIntOrNull() ?: 0,
            kind = kind,
            genre = genres.firstOrNull().orEmpty(),
            summary = obj.optString("overview", ""),
            rating = obj.optDouble("vote_average").takeIf { it > 0 }?.let { "%.1f".format(Locale.US, it) }.orEmpty(),
            duration = runtime ?: "",
            art = "✦",
            posterUrl = imageUrl(obj.optString("poster_path", "")),
            backdropUrl = imageUrl(obj.optString("backdrop_path", ""), width = "w1280"),
            providerId = providerId,
            isDemo = false,
        )
    }

    private fun JSONArray?.asList(): List<JSONObject> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optJSONObject(it) }
    }

    private fun JSONArray?.toSeasonInfo(): List<SeasonInfo> = asList().mapNotNull { season ->
        val number = season.optInt("season_number", -1)
        if (number < 0) null else SeasonInfo(
            number = number,
            name = season.optString("name", "Season $number"),
            episodeCount = season.optInt("episode_count"),
        )
    }

    private fun imageUrl(path: String, width: String = "w500"): String? =
        path.takeIf { it.startsWith("/") }?.let { "https://image.tmdb.org/t/p/$width$it" }

    private fun genreName(id: Int): String? = GENRES[id]

    private companion object {
        const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
        val GENRES = mapOf(
            12 to "Adventure", 14 to "Fantasy", 16 to "Animation", 18 to "Drama",
            27 to "Horror", 28 to "Action", 35 to "Comedy", 36 to "History",
            37 to "Western", 53 to "Thriller", 80 to "Crime", 99 to "Documentary",
            878 to "Science Fiction", 9648 to "Mystery", 10402 to "Music",
            10749 to "Romance", 10751 to "Family", 10752 to "War", 10759 to "Action & Adventure",
            10765 to "Sci-Fi & Fantasy",
        )
    }
}
