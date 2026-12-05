package com.auria.music.ui.screens.explore

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Track
import com.auria.music.domain.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A list of tracks that is loading, failed, or loaded. Shared by Explore charts and genre pages. */
data class TrackListState(
    val isLoading: Boolean = true,
    val tracks: List<Track> = emptyList(),
    val error: AppError? = null,
)

private suspend fun loadTracks(block: suspend () -> Outcome<List<Track>>): TrackListState =
    when (val result = block()) {
        is Outcome.Success -> TrackListState(isLoading = false, tracks = result.value)
        is Outcome.Failure -> TrackListState(isLoading = false, error = result.error)
    }

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val catalog: CatalogRepository,
) : ViewModel() {

    private val _charts = MutableStateFlow(TrackListState())
    val charts: StateFlow<TrackListState> = _charts.asStateFlow()

    private var job: Job? = null

    init {
        load()
    }

    fun load() {
        job?.cancel()
        job = viewModelScope.launch {
            _charts.value = TrackListState(isLoading = true)
            _charts.value = loadTracks { catalog.topTracks(limit = 10) }
        }
    }
}

/** Tracks for one genre. The genre tag arrives as the "tag" navigation argument. */
@HiltViewModel
class GenreViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogRepository,
) : ViewModel() {

    val tag: String = savedStateHandle.get<String>("tag").orEmpty()

    private val _state = MutableStateFlow(TrackListState())
    val state: StateFlow<TrackListState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        load()
    }

    fun load() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = TrackListState(isLoading = true)
            _state.value = loadTracks { catalog.tracksByTag(tag) }
        }
    }
}
