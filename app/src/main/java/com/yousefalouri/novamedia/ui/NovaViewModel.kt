package com.yousefalouri.novamedia.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yousefalouri.novamedia.data.MediaItem
import com.yousefalouri.novamedia.data.MediaStateEntity
import com.yousefalouri.novamedia.data.NovaRepository
import com.yousefalouri.novamedia.data.SourceEntity
import com.yousefalouri.novamedia.data.demoCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
)

@HiltViewModel
class NovaViewModel @Inject constructor(
    private val repository: NovaRepository,
) : ViewModel() {
    private val transient = kotlinx.coroutines.flow.MutableStateFlow(NovaUiState())

    val state: StateFlow<NovaUiState> = combine(
        repository.mediaStates,
        repository.sources,
        repository.isDarkTheme,
        transient,
    ) { media, sources, dark, temporary ->
        temporary.copy(mediaStates = media, sources = sources, darkTheme = dark)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NovaUiState())

    fun toggleFavorite(id: String) = viewModelScope.launch { repository.toggleFavorite(id) }
    fun toggleWatched(id: String) = viewModelScope.launch { repository.toggleWatched(id) }
    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { repository.setDarkTheme(enabled) }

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
        repository.setSourceEnabled(source.id, !source.enabled)
    }
    fun refreshSource(source: SourceEntity) = addSource(source.manifestUrl)
    fun removeSource(source: SourceEntity) = viewModelScope.launch { repository.removeSource(source.id) }

    fun beginPlayback(item: MediaItem, url: String, startPositionMs: Long = 0L) {
        transient.value = transient.value.copy(
            playbackUrl = url,
            playbackItemId = item.id,
            playbackStartPositionMs = startPositionMs.coerceAtLeast(0),
        )
    }

    fun savePlayback(positionMs: Long, durationMs: Long) {
        val current = transient.value
        val id = current.playbackItemId ?: return
        val url = current.playbackUrl ?: return
        viewModelScope.launch { repository.savePlayback(id, url, positionMs, durationMs) }
    }
}
