package com.auria.music.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.SearchResults
import com.auria.music.domain.model.YouTubeVideo
import com.auria.music.domain.repository.CatalogRepository
import com.auria.music.domain.repository.SearchHistoryRepository
import com.auria.music.domain.repository.YouTubeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SearchTab { All, Songs, Artists, Albums, Playlists, YouTube }

/** YouTube results appear on the All and YouTube tabs only; other tabs never spend API quota. */
internal fun SearchTab.showsYouTube(): Boolean = this == SearchTab.All || this == SearchTab.YouTube

/** What the screen body shows: history and trending, live suggestions, or results. */
enum class SearchMode { Idle, Suggestions, Results }

data class SearchUiState(
    val query: String = "",
    val mode: SearchMode = SearchMode.Idle,
    val history: List<String> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val trending: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val results: SearchResults? = null,
    val tab: SearchTab = SearchTab.All,
    /** YouTube results for [query]; null until loaded. Loaded only on the All and YouTube tabs. */
    val youTube: Outcome<List<YouTubeVideo>>? = null,
    val isLoadingYouTube: Boolean = false,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val history: SearchHistoryRepository,
    private val youTube: YouTubeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    /** Raw text typed so far; drives the debounced suggestions pipeline. */
    private val typedText = MutableStateFlow("")
    private var searchJob: Job? = null
    private var youTubeJob: Job? = null

    init {
        viewModelScope.launch {
            history.observeRecent(limit = 10).collect { items ->
                _uiState.update { it.copy(history = items) }
            }
        }
        observeSuggestions()
        loadTrending()
    }

    fun onQueryChange(value: String) {
        typedText.value = value
        if (value.isBlank()) {
            searchJob?.cancel()
            _uiState.update {
                it.copy(
                    query = value,
                    mode = SearchMode.Idle,
                    suggestions = emptyList(),
                    results = null,
                    isSearching = false,
                )
            }
        } else {
            _uiState.update { it.copy(query = value, mode = SearchMode.Suggestions) }
        }
    }

    /** Runs a full search for [raw] (defaults to the current text), remembers it, and shows results. */
    fun submit(raw: String = _uiState.value.query) {
        val query = raw.trim()
        if (query.isEmpty()) return
        searchJob?.cancel()
        youTubeJob?.cancel()
        _uiState.update {
            it.copy(
                query = query,
                mode = SearchMode.Results,
                isSearching = true,
                results = null,
                youTube = null,
                isLoadingYouTube = false,
            )
        }
        // A YouTube search costs API quota, so it only runs on the tabs that show YouTube results.
        if (_uiState.value.tab.showsYouTube()) loadYouTube()
        searchJob = viewModelScope.launch {
            history.add(query)
            val results = catalog.search(query)
            _uiState.update { it.copy(isSearching = false, results = results) }
        }
    }

    fun clearQuery() = onQueryChange("")

    fun selectTab(tab: SearchTab) {
        _uiState.update { it.copy(tab = tab) }
        val state = _uiState.value
        if (tab.showsYouTube() && state.youTube == null && !state.isLoadingYouTube) loadYouTube()
    }

    /** Searches YouTube for the current query. Also used by the retry button. */
    fun loadYouTube() {
        val query = _uiState.value.query.trim()
        if (query.isEmpty()) return
        youTubeJob?.cancel()
        _uiState.update { it.copy(isLoadingYouTube = true, youTube = null) }
        youTubeJob = viewModelScope.launch {
            val result = youTube.searchVideos(query)
            _uiState.update { it.copy(isLoadingYouTube = false, youTube = result) }
        }
    }

    fun removeFromHistory(query: String) {
        viewModelScope.launch { history.remove(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { history.clear() }
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun observeSuggestions() {
        viewModelScope.launch {
            typedText
                .debounce(250)
                .distinctUntilChanged()
                .mapLatest { text ->
                    val query = text.trim()
                    if (query.isEmpty()) emptyList() else buildSuggestions(query)
                }
                .collect { suggestions ->
                    _uiState.update { it.copy(suggestions = suggestions) }
                }
        }
    }

    /** Matching past searches first, then artist names from the catalog. */
    private suspend fun buildSuggestions(query: String): List<String> {
        val fromHistory = history.matching(query, limit = 3)
        val fromArtists = when (val result = catalog.searchArtists(query, limit = 5)) {
            is Outcome.Success -> result.value.map { it.name }
            is Outcome.Failure -> emptyList()
        }
        return (fromHistory + fromArtists)
            .distinctBy { it.lowercase() }
            .take(6)
    }

    /**
     * Jamendo has no "trending searches" feed, so the names of this week's most popular
     * artists are used instead. If it fails the section is simply not shown.
     */
    private fun loadTrending() {
        viewModelScope.launch {
            val names = when (val result = catalog.popularArtists(limit = 8)) {
                is Outcome.Success -> result.value.map { it.name }
                is Outcome.Failure -> emptyList()
            }
            _uiState.update { it.copy(trending = names) }
        }
    }
}
