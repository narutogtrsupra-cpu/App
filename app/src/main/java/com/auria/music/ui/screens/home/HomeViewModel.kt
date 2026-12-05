package com.auria.music.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Artist
import com.auria.music.domain.model.Track
import com.auria.music.domain.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * @property error set only when EVERY section failed. If some sections loaded, they are
 * shown and the failed ones are simply hidden, so one bad request never blanks the screen.
 */
data class HomeUiState(
    val isLoading: Boolean = true,
    val trending: List<Track> = emptyList(),
    val recommended: List<Track> = emptyList(),
    val newReleases: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val error: AppError? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalog: CatalogRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    /** Loads all sections in parallel. Safe to call repeatedly (retry); an in-flight load is replaced. */
    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = HomeUiState(isLoading = true)

            coroutineScope {
                val trendingDeferred = async { catalog.trendingTracks() }
                val recommendedDeferred = async { catalog.recommendedTracks() }
                val releasesDeferred = async { catalog.newReleases() }
                val artistsDeferred = async { catalog.popularArtists() }

                val trending = trendingDeferred.await()
                val recommended = recommendedDeferred.await()
                val releases = releasesDeferred.await()
                val artists = artistsDeferred.await()

                val failures = listOf<Outcome<Any>>(trending, recommended, releases, artists)
                    .filterIsInstance<Outcome.Failure>()

                _uiState.value = HomeUiState(
                    isLoading = false,
                    trending = trending.valueOrEmpty(),
                    recommended = recommended.valueOrEmpty(),
                    newReleases = releases.valueOrEmpty(),
                    artists = artists.valueOrEmpty(),
                    error = if (failures.size == 4) failures.first().error else null,
                )
            }
        }
    }

    private fun <T> Outcome<List<T>>.valueOrEmpty(): List<T> = when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> emptyList()
    }
}
