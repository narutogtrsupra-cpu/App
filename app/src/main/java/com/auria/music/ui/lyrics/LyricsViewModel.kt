package com.auria.music.ui.lyrics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.TrackSource
import com.auria.music.domain.repository.LyricsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface LyricsUiState {
    data object Loading : LyricsUiState
    data class Found(val text: String) : LyricsUiState
    /** The source has no lyrics for this song. */
    data object NotFound : LyricsUiState
    /** This kind of song (a file on the device) has no lyrics service. */
    data object Unsupported : LyricsUiState
    data class Error(val error: AppError) : LyricsUiState
}

@HiltViewModel
class LyricsViewModel @Inject constructor(
    private val repository: LyricsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<LyricsUiState>(LyricsUiState.Loading)
    val state: StateFlow<LyricsUiState> = _state.asStateFlow()

    private val cache = HashMap<String, String?>()
    private var job: Job? = null

    fun load(track: Track) {
        job?.cancel()
        if (track.source != TrackSource.Jamendo) {
            _state.value = LyricsUiState.Unsupported
            return
        }
        if (cache.containsKey(track.id)) {
            _state.value = cache[track.id]?.let { LyricsUiState.Found(it) } ?: LyricsUiState.NotFound
            return
        }
        _state.value = LyricsUiState.Loading
        job = viewModelScope.launch {
            _state.value = when (val result = repository.lyricsFor(track)) {
                is Outcome.Success -> {
                    cache[track.id] = result.value
                    result.value?.let { LyricsUiState.Found(it) } ?: LyricsUiState.NotFound
                }
                is Outcome.Failure -> LyricsUiState.Error(result.error)
            }
        }
    }
}
