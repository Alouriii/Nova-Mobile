package com.yousefalouri.novamedia.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yousefalouri.novamedia.data.MediaItem
import com.yousefalouri.novamedia.data.MediaStateEntity
import com.yousefalouri.novamedia.data.CustomListEntity
import com.yousefalouri.novamedia.data.CustomListItemEntity
import com.yousefalouri.novamedia.data.CatalogRepository
import com.yousefalouri.novamedia.data.EpisodeInfo
import com.yousefalouri.novamedia.data.MediaDetails
import com.yousefalouri.novamedia.data.NovaRepository
import com.yousefalouri.novamedia.data.RecentSearchEntity
import com.yousefalouri.novamedia.data.SourceEntity
import com.yousefalouri.novamedia.data.demoCatalog
import com.yousefalouri.novamedia.data.MetadataProviderNotConfigured
import com.yousefalouri.novamedia.data.PlaybackProgressPolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NovaUiState(
    val catalog: List<MediaItem> = demoCatalog,
    val mediaStates: List<MediaStateEntity> = emptyList(),
    val sources: List<SourceEntity> = emptyList(),
    val darkTheme: Boolean = true,
    val sourceBusy: Boolean = false,
    val sourceMessage: String? = null,
    val playbackUrl: String? = null,
    val playbackItemId: String? = null,
    val playbackStartPositionMs: Long = 0L,
    val catalogLoading: Boolean = false,
    val catalogMessage: String? = null,
    val catalogIsDemo: Boolean = true,
    val trendingCatalog: List<MediaItem> = emptyList(),
    val popularMoviesCatalog: List<MediaItem> = emptyList(),
    val popularSeriesCatalog: List<MediaItem> = emptyList(),
    val topRatedCatalog: List<MediaItem> = emptyList(),
    val currentCatalogPage: Int = 1,
    val hasMoreCatalog: Boolean = false,
    val searchResults: List<MediaItem> = emptyList(),
    val searchBusy: Boolean = false,
    val searchMessage: String? = null,
    val recentSearches: List<RecentSearchEntity> = emptyList(),
    val customLists: List<CustomListEntity> = emptyList(),
    val listMessage: String? = null,
    val selectedListId: String? = null,
    val selectedListItems: List<CustomListItemEntity> = emptyList(),
    val details: MediaDetails? = null,
    val episodes: List<EpisodeInfo> = emptyList(),
    val episodesLoading: Boolean = false,
    val detailsLoading: Boolean = false,
    val detailsMessage: String? = null,
    val tokenConfigured: Boolean = false,
    val appLanguage: String = "en",
)

@HiltViewModel
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NovaViewModel @Inject constructor(
    private val repository: NovaRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {
    private val transient = kotlinx.coroutines.flow.MutableStateFlow(NovaUiState())
    private val selectedList = MutableStateFlow<String?>(null)
    private var searchJob: Job? = null
    private var detailsJob: Job? = null
    private var episodesJob: Job? = null

    val state: StateFlow<NovaUiState> = combine(
        repository.mediaStates,
        repository.sources,
        repository.isDarkTheme,
        repository.tmdbToken,
        repository.customLists,
        repository.recentSearches,
        repository.appLanguage,
        selectedList,
        selectedList.flatMapLatest { id -> id?.let(repository::listItems) ?: flowOf(emptyList()) },
        transient,
    ) { values ->
        val temporary = values[9] as NovaUiState
        temporary.copy(
            mediaStates = values[0] as List<MediaStateEntity>,
            sources = values[1] as List<SourceEntity>,
            darkTheme = values[2] as Boolean,
            tokenConfigured = !(values[3] as String?).isNullOrBlank(),
            customLists = values[4] as List<CustomListEntity>,
            recentSearches = values[5] as List<RecentSearchEntity>,
            appLanguage = values[6] as String,
            selectedListId = values[7] as String?,
            selectedListItems = values[8] as List<CustomListItemEntity>,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NovaUiState())

    init {
        viewModelScope.launch {
            val tokenConfigured = repository.tmdbToken.first()?.isNotBlank() == true
            if (tokenConfigured) refreshCatalog()
            else transient.value = transient.value.copy(
                catalogMessage = "TMDB is not configured. Showing clearly labeled sample titles.",
            )
        }
    }

    fun toggleFavorite(id: String) = viewModelScope.launch { repository.toggleFavorite(id) }
    fun toggleWatched(id: String) = viewModelScope.launch { repository.toggleWatched(id) }
    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { repository.setDarkTheme(enabled) }
    fun setAppLanguage(languageTag: String) = viewModelScope.launch {
        repository.setAppLanguage(languageTag)
    }
    fun setTmdbToken(token: String) = viewModelScope.launch {
        try {
            repository.saveTmdbToken(token)
            transient.value = transient.value.copy(catalogMessage = "TMDB token saved securely on this device.")
            if (token.isNotBlank()) refreshCatalog()
            else transient.value = transient.value.copy(
                catalog = demoCatalog,
                trendingCatalog = emptyList(),
                popularMoviesCatalog = emptyList(),
                popularSeriesCatalog = emptyList(),
                topRatedCatalog = emptyList(),
                currentCatalogPage = 1,
                hasMoreCatalog = false,
                catalogIsDemo = true,
                catalogMessage = "TMDB token removed. Showing sample titles.",
            )
        } catch (error: Exception) {
            transient.value = transient.value.copy(catalogMessage = error.message ?: "Could not save the token.")
        }
    }

    fun refreshCatalog(page: Int = 1) = viewModelScope.launch {
        transient.value = transient.value.copy(catalogLoading = true, catalogMessage = null)
        try {
            val (trending, movies, series, topRated) = coroutineScope {
                val trending = async { catalogRepository.trending(page) }
                val movies = async { catalogRepository.popularMovies(page) }
                val series = async { catalogRepository.popularSeries(page) }
                val topRated = async { catalogRepository.topRatedMovies(page) }
                listOf(trending.await(), movies.await(), series.await(), topRated.await())
            }
            val merged = (trending.items + movies.items + series.items).distinctBy { it.id }
            val previous = transient.value.catalog.takeIf { page > 1 && !transient.value.catalogIsDemo }.orEmpty()
            transient.value = transient.value.copy(
                catalog = (previous + merged).distinctBy { it.id },
                trendingCatalog = appendPage(transient.value.trendingCatalog, trending.items, page),
                popularMoviesCatalog = appendPage(transient.value.popularMoviesCatalog, movies.items, page),
                popularSeriesCatalog = appendPage(transient.value.popularSeriesCatalog, series.items, page),
                topRatedCatalog = appendPage(transient.value.topRatedCatalog, topRated.items, page),
                currentCatalogPage = page,
                hasMoreCatalog = listOf(trending, movies, series, topRated).any { it.page < it.totalPages },
                catalogLoading = false,
                catalogIsDemo = false,
                catalogMessage = if (listOf(trending, movies, series, topRated).any { it.fromCache }) {
                    "Showing cached TMDB metadata while offline."
                } else null,
            )
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            val message = if (error is MetadataProviderNotConfigured) {
                "TMDB is not configured. Showing clearly labeled sample titles."
            } else {
                "Could not refresh TMDB metadata: ${error.message ?: "network error"}"
            }
            transient.value = transient.value.copy(
                catalog = demoCatalog,
                trendingCatalog = emptyList(),
                popularMoviesCatalog = emptyList(),
                popularSeriesCatalog = emptyList(),
                topRatedCatalog = emptyList(),
                currentCatalogPage = 1,
                hasMoreCatalog = false,
                catalogLoading = false,
                catalogIsDemo = true,
                catalogMessage = message,
            )
        }
    }

    private fun appendPage(old: List<MediaItem>, new: List<MediaItem>, page: Int): List<MediaItem> =
        ((if (page > 1) old else emptyList()) + new).distinctBy { it.id }

    fun searchTitles(query: String) {
        searchJob?.cancel()
        val normalized = query.trim()
        if (normalized.isEmpty()) {
            transient.value = transient.value.copy(searchResults = emptyList(), searchBusy = false, searchMessage = null)
            return
        }
        searchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(350)
            transient.value = transient.value.copy(searchBusy = true, searchMessage = null)
            try {
                val token = repository.tmdbToken.first()
                if (token.isNullOrBlank()) {
                    val results = demoCatalog.filter { it.title.contains(normalized, ignoreCase = true) }
                    transient.value = transient.value.copy(
                        searchResults = results,
                        searchBusy = false,
                        searchMessage = "Sample catalog search · configure TMDB for real results.",
                    )
                } else {
                    val page = catalogRepository.search(normalized)
                    transient.value = transient.value.copy(
                        searchResults = page.items,
                        searchBusy = false,
                        searchMessage = if (page.fromCache) "Showing cached search results." else null,
                    )
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                transient.value = transient.value.copy(
                    searchBusy = false,
                    searchResults = emptyList(),
                    searchMessage = error.message ?: "Search failed.",
                )
            }
        }
    }

    fun rememberSearch(query: String) = viewModelScope.launch { repository.saveRecentSearch(query) }
    fun deleteRecentSearch(query: String) = viewModelScope.launch { repository.deleteRecentSearch(query) }

    fun createList(name: String) = viewModelScope.launch {
        try {
            val id = repository.createList(name)
            selectedList.value = id
            transient.value = transient.value.copy(listMessage = null)
        } catch (error: Exception) {
            transient.value = transient.value.copy(listMessage = error.message ?: "Could not create list.")
        }
    }
    fun selectList(id: String?) { selectedList.value = id }
    fun renameList(id: String, name: String) = viewModelScope.launch {
        try {
            repository.renameList(id, name)
            transient.value = transient.value.copy(listMessage = null)
        } catch (error: Exception) {
            transient.value = transient.value.copy(listMessage = error.message ?: "Could not rename list.")
        }
    }
    fun deleteList(id: String) = viewModelScope.launch {
        try {
            repository.removeList(id)
            if (selectedList.value == id) selectedList.value = null
            transient.value = transient.value.copy(listMessage = null)
        } catch (error: Exception) {
            transient.value = transient.value.copy(listMessage = error.message ?: "Could not delete list.")
        }
    }
    fun addToList(id: String, item: MediaItem) = viewModelScope.launch {
        try {
            repository.addToList(id, item)
            transient.value = transient.value.copy(listMessage = null)
        } catch (error: Exception) {
            transient.value = transient.value.copy(listMessage = error.message ?: "Could not add title to list.")
        }
    }
    fun removeFromList(id: String, contentId: String) = viewModelScope.launch {
        try {
            repository.removeFromList(id, contentId)
            transient.value = transient.value.copy(listMessage = null)
        } catch (error: Exception) {
            transient.value = transient.value.copy(listMessage = error.message ?: "Could not remove title from list.")
        }
    }
    fun clearPlaybackHistory(contentId: String) = viewModelScope.launch {
        try {
            repository.clearPlaybackHistory(contentId)
        } catch (error: Exception) {
            transient.value = transient.value.copy(catalogMessage = error.message ?: "Could not clear playback history.")
        }
    }

    fun continuePlayback(item: MediaItem, fallbackToDetails: () -> Unit, onResume: (String, Long) -> Unit) =
        viewModelScope.launch {
            val saved = state.value.mediaStates.firstOrNull { it.contentId == item.id }
            val url = repository.storedPlaybackUri(item.id)
            if (url == null || saved == null) fallbackToDetails()
            else onResume(
                url,
                PlaybackProgressPolicy.resumePosition(saved.positionMs, saved.durationMs),
            )
        }

    fun loadDetails(item: MediaItem) {
        detailsJob?.cancel()
        episodesJob?.cancel()
        if (item.isDemo || item.providerId == null) {
            transient.value = transient.value.copy(
                details = null,
                episodes = emptyList(),
                detailsLoading = false,
                episodesLoading = false,
                detailsMessage = null,
            )
            return
        }
        detailsJob = viewModelScope.launch {
            transient.value = transient.value.copy(
                details = null,
                episodes = emptyList(),
                detailsLoading = true,
                episodesLoading = false,
                detailsMessage = null,
            )
            try {
                val details = catalogRepository.details(item)
                transient.value = transient.value.copy(details = details, detailsLoading = false)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                transient.value = transient.value.copy(
                    detailsLoading = false,
                    detailsMessage = error.message ?: "Could not load title details.",
                )
            }
        }
    }

    fun loadEpisodes(seriesId: Int, seasonNumber: Int) {
        episodesJob?.cancel()
        episodesJob = viewModelScope.launch {
            transient.value = transient.value.copy(episodesLoading = true, detailsMessage = null)
            try {
                transient.value = transient.value.copy(
                    episodes = catalogRepository.episodes(seriesId, seasonNumber),
                    episodesLoading = false,
                )
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                transient.value = transient.value.copy(
                    episodesLoading = false,
                    detailsMessage = error.message ?: "Could not load episodes.",
                )
            }
        }
    }

    fun addSource(url: String) = viewModelScope.launch {
        transient.value = transient.value.copy(sourceBusy = true, sourceMessage = null)
        try {
            val source = repository.addSource(url)
            transient.value = transient.value.copy(sourceBusy = false, sourceMessage = "Added ${source.name}.")
        } catch (error: Exception) {
            transient.value = transient.value.copy(
                sourceBusy = false,
                sourceMessage = error.message ?: "Could not add this source.",
            )
        }
    }

    fun clearSourceMessage() { transient.value = transient.value.copy(sourceMessage = null) }
    fun toggleSource(source: SourceEntity) = viewModelScope.launch {
        try {
            repository.setSourceEnabled(source.id, !source.enabled)
            transient.value = transient.value.copy(sourceMessage = null)
        } catch (error: Exception) {
            transient.value = transient.value.copy(sourceMessage = error.message ?: "Could not update this source.")
        }
    }
    fun refreshSource(source: SourceEntity) = viewModelScope.launch {
        transient.value = transient.value.copy(sourceBusy = true, sourceMessage = null)
        try {
            val updated = repository.refreshSource(source.id)
            transient.value = transient.value.copy(sourceBusy = false, sourceMessage = "Updated ${updated.name}.")
        } catch (error: Exception) {
            transient.value = transient.value.copy(
                sourceBusy = false,
                sourceMessage = error.message ?: "Could not refresh this source.",
            )
        }
    }
    fun removeSource(source: SourceEntity) = viewModelScope.launch {
        try {
            repository.removeSource(source.id)
            transient.value = transient.value.copy(sourceMessage = null)
        } catch (error: Exception) {
            transient.value = transient.value.copy(sourceMessage = error.message ?: "Could not remove this source.")
        }
    }

    fun beginPlayback(item: MediaItem, url: String, startPositionMs: Long = 0L) {
        transient.value = transient.value.copy(
            playbackUrl = url,
            playbackItemId = item.id,
            playbackStartPositionMs = startPositionMs.coerceAtLeast(0),
        )
    }

    fun savePlayback(contentId: String, mediaUri: String, positionMs: Long, durationMs: Long) {
        val current = transient.value
        if (current.playbackItemId == contentId && current.playbackUrl == mediaUri) {
            transient.value = current.copy(playbackStartPositionMs = positionMs.coerceAtLeast(0))
        }
        viewModelScope.launch { repository.savePlayback(contentId, mediaUri, positionMs, durationMs) }
    }
}
