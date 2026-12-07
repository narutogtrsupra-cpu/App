package com.auria.music.ui.screens.search

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.R
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.Album
import com.auria.music.domain.model.Artist
import com.auria.music.domain.model.OnlinePlaylist
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.YouTubeVideo
import com.auria.music.ui.common.formatDuration
import com.auria.music.ui.common.message
import com.auria.music.ui.library.TrackMenuButton
import com.auria.music.ui.components.AuriaChip
import com.auria.music.ui.components.EmptyState
import com.auria.music.ui.components.ErrorState
import com.auria.music.ui.components.MediaRow
import com.auria.music.ui.components.OpenProviderButton
import com.auria.music.ui.components.SectionHeader
import com.auria.music.ui.components.SkeletonTrackRow
import com.auria.music.ui.components.TrackRow
import com.auria.music.ui.theme.Spacing

@Composable
fun SearchScreen(
    onPlayTracks: (List<Track>, Int) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onPlaylistClick: (OnlinePlaylist) -> Unit,
    onOpenUrl: (String) -> Unit,
    onPlayYouTube: (YouTubeVideo) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    // The text field keeps its own value (cursor and selection) and mirrors the ViewModel,
    // which can also change the query (tapping a suggestion or clearing).
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(state.query))
    }
    LaunchedEffect(state.query) {
        if (state.query != text.text) {
            text = TextFieldValue(state.query, TextRange(state.query.length))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Spacer(Modifier.height(Spacing.lg))
        SearchField(
            value = text,
            onValueChange = {
                text = it
                viewModel.onQueryChange(it.text)
            },
            onSearch = {
                viewModel.submit(text.text)
                focusManager.clearFocus()
            },
            onClear = viewModel::clearQuery,
        )
        Spacer(Modifier.height(Spacing.md))

        Crossfade(targetState = state.mode, label = "searchMode", modifier = Modifier.weight(1f)) { mode ->
            when (mode) {
                SearchMode.Idle -> IdleContent(
                    state = state,
                    focusManager = focusManager,
                    onQuery = viewModel::submit,
                    onRemove = viewModel::removeFromHistory,
                    onClearAll = viewModel::clearHistory,
                )
                SearchMode.Suggestions -> SuggestionsContent(
                    state = state,
                    focusManager = focusManager,
                    onQuery = viewModel::submit,
                )
                SearchMode.Results -> ResultsContent(
                    state = state,
                    onTabSelected = viewModel::selectTab,
                    onRetry = { viewModel.submit() },
                    onRetryYouTube = viewModel::loadYouTube,
                    onPlayYouTube = onPlayYouTube,
                    onPlayTracks = onPlayTracks,
                    onArtistClick = onArtistClick,
                    onAlbumClick = onAlbumClick,
                    onPlaylistClick = onPlaylistClick,
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
) {
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg),
        placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (value.text.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_query))
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

@Composable
private fun IdleContent(
    state: SearchUiState,
    focusManager: FocusManager,
    onQuery: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    if (state.history.isEmpty() && state.trending.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                icon = Icons.Rounded.Search,
                title = stringResource(R.string.search_idle_title),
                message = stringResource(R.string.search_idle_message),
            )
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
        if (state.history.isNotEmpty()) {
            item(key = "history_header") {
                SectionHeader(
                    title = stringResource(R.string.search_recent),
                    actionLabel = stringResource(R.string.search_clear_all),
                    onAction = onClearAll,
                )
            }
            items(items = state.history, key = { "history_$it" }) { query ->
                QueryRow(
                    icon = Icons.Rounded.History,
                    text = query,
                    onClick = {
                        focusManager.clearFocus()
                        onQuery(query)
                    },
                    onRemove = { onRemove(query) },
                )
            }
        }
        if (state.trending.isNotEmpty()) {
            item(key = "trending") {
                Column(modifier = Modifier.padding(top = Spacing.lg)) {
                    SectionHeader(title = stringResource(R.string.search_trending))
                    Spacer(Modifier.height(Spacing.md))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Spacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        items(items = state.trending, key = { it }) { name ->
                            AuriaChip(
                                label = name,
                                selected = false,
                                onClick = {
                                    focusManager.clearFocus()
                                    onQuery(name)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionsContent(
    state: SearchUiState,
    focusManager: FocusManager,
    onQuery: (String) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
        // First row always offers to search for exactly what was typed.
        item(key = "suggestion_exact") {
            QueryRow(
                icon = Icons.Rounded.Search,
                text = state.query.trim(),
                onClick = {
                    focusManager.clearFocus()
                    onQuery(state.query)
                },
            )
        }
        items(items = state.suggestions, key = { "suggestion_$it" }) { suggestion ->
            if (!suggestion.equals(state.query.trim(), ignoreCase = true)) {
                QueryRow(
                    icon = Icons.Rounded.Search,
                    text = suggestion,
                    onClick = {
                        focusManager.clearFocus()
                        onQuery(suggestion)
                    },
                )
            }
        }
    }
}

@Composable
private fun QueryRow(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = Spacing.lg, end = if (onRemove == null) Spacing.lg else Spacing.xs)
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(Spacing.lg))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_remove_history),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResultsContent(
    state: SearchUiState,
    onTabSelected: (SearchTab) -> Unit,
    onRetry: () -> Unit,
    onRetryYouTube: () -> Unit,
    onPlayYouTube: (YouTubeVideo) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onPlaylistClick: (OnlinePlaylist) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            items(items = SearchTab.entries, key = { it.name }) { tab ->
                AuriaChip(
                    label = stringResource(tab.labelRes()),
                    selected = tab == state.tab,
                    onClick = { onTabSelected(tab) },
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))

        if (state.tab == SearchTab.YouTube) {
            YouTubeResults(
                state = state,
                onRetry = onRetryYouTube,
                onPlay = onPlayYouTube,
                onOpenUrl = onOpenUrl,
            )
            return@Column
        }

        if (state.tab == SearchTab.All) {
            UnifiedResults(
                state = state,
                onRetry = onRetry,
                onRetryYouTube = onRetryYouTube,
                onPlayYouTube = onPlayYouTube,
                onPlayTracks = onPlayTracks,
                onOpenUrl = onOpenUrl,
                onShowMore = onTabSelected,
            )
            return@Column
        }

        val results = state.results
        if (state.isSearching || results == null) {
            Column {
                repeat(7) { SkeletonTrackRow() }
            }
            return@Column
        }

        val songs = (results.tracks as? Outcome.Success)?.value.orEmpty()
        when (state.tab) {
            SearchTab.Songs -> ResultList(
                outcome = results.tracks,
                query = state.query,
                onRetry = onRetry,
                key = { it.id },
            ) { track ->
                TrackRow(
                    title = track.title,
                    artist = track.artist,
                    artworkUrl = track.artworkUrl,
                    onClick = { onPlayTracks(songs, songs.indexOf(track)) },
                    trailing = {
                        Row {
                            OpenProviderButton(track.webUrl, onOpenUrl)
                            TrackMenuButton(track)
                        }
                    },
                )
            }
            SearchTab.Artists -> ResultList(
                outcome = results.artists,
                query = state.query,
                onRetry = onRetry,
                key = { it.id },
            ) { artist ->
                MediaRow(
                    title = artist.name,
                    subtitle = null,
                    artworkUrl = artist.imageUrl,
                    artworkShape = CircleShape,
                    onClick = { onArtistClick(artist) },
                    trailing = { OpenProviderButton(artist.webUrl, onOpenUrl) },
                )
            }
            SearchTab.Albums -> ResultList(
                outcome = results.albums,
                query = state.query,
                onRetry = onRetry,
                key = { it.id },
            ) { album ->
                MediaRow(
                    title = album.name,
                    subtitle = album.artist,
                    artworkUrl = album.artworkUrl,
                    onClick = { onAlbumClick(album) },
                    trailing = { OpenProviderButton(album.webUrl, onOpenUrl) },
                )
            }
            SearchTab.Playlists -> ResultList(
                outcome = results.playlists,
                query = state.query,
                onRetry = onRetry,
                key = { it.id },
            ) { playlist ->
                MediaRow(
                    title = playlist.name,
                    subtitle = playlist.creator,
                    artworkUrl = null,
                    onClick = { onPlaylistClick(playlist) },
                    trailing = { OpenProviderButton(playlist.webUrl, onOpenUrl) },
                )
            }
            SearchTab.All, SearchTab.YouTube -> Unit // handled above, before the Jamendo loading check
        }
    }
}

@Composable
private fun YouTubeResults(
    state: SearchUiState,
    onRetry: () -> Unit,
    onPlay: (YouTubeVideo) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val outcome = state.youTube
    if (state.isLoadingYouTube || outcome == null) {
        Column { repeat(7) { SkeletonTrackRow() } }
        return
    }
    Text(
        text = stringResource(R.string.youtube_search_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
    )
    ResultList(
        outcome = outcome,
        query = state.query,
        onRetry = onRetry,
        key = { it.id },
    ) { video ->
        MediaRow(
            title = video.title,
            subtitle = if (video.durationMs > 0) {
                "${video.channelTitle} \u2022 ${formatDuration(video.durationMs)}"
            } else {
                video.channelTitle
            },
            artworkUrl = video.thumbnailUrl,
            onClick = { onPlay(video) },
            trailing = { OpenProviderButton(video.watchUrl, onOpenUrl) },
        )
    }
}

private const val UNIFIED_SECTION_LIMIT = 5

/**
 * The All tab: YouTube and Jamendo results as two separate, clearly labelled sections. They come from different
 * catalogues with no shared ranking, so they are not mixed into one list that would imply a false order.
 * Each source succeeds or fails on its own.
 */
@Composable
private fun UnifiedResults(
    state: SearchUiState,
    onRetry: () -> Unit,
    onRetryYouTube: () -> Unit,
    onPlayYouTube: (YouTubeVideo) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenUrl: (String) -> Unit,
    onShowMore: (SearchTab) -> Unit,
) {
    val youTubeOutcome = state.youTube
    val jamendo = state.results?.tracks
    if ((state.isLoadingYouTube || youTubeOutcome == null) && (state.isSearching || jamendo == null)) {
        Column { repeat(7) { SkeletonTrackRow() } }
        return
    }
    val jamendoLabel = stringResource(R.string.source_jamendo)
    val youTubeLabel = stringResource(R.string.source_youtube)
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
        item(key = "yt-header") {
            SectionHeader(
                title = youTubeLabel,
                actionLabel = stringResource(R.string.search_see_all),
                onAction = { onShowMore(SearchTab.YouTube) },
            )
        }
        when {
            state.isLoadingYouTube || youTubeOutcome == null -> item(key = "yt-loading") {
                Column { repeat(3) { SkeletonTrackRow() } }
            }
            youTubeOutcome is Outcome.Failure -> item(key = "yt-error") {
                SourceProblem(youTubeOutcome.error.message(), onRetryYouTube)
            }
            youTubeOutcome is Outcome.Success && youTubeOutcome.value.isEmpty() -> item(key = "yt-empty") {
                SourceNote(stringResource(R.string.search_source_empty, youTubeLabel))
            }
            youTubeOutcome is Outcome.Success -> items(
                items = youTubeOutcome.value.take(UNIFIED_SECTION_LIMIT),
                key = { "yt-${it.id}" },
            ) { video ->
                MediaRow(
                    title = video.title,
                    subtitle = buildString {
                        append(video.channelTitle)
                        if (video.durationMs > 0) append(" • ").append(formatDuration(video.durationMs))
                        append(" • ").append(youTubeLabel)
                    },
                    artworkUrl = video.thumbnailUrl,
                    onClick = { onPlayYouTube(video) },
                    trailing = { OpenProviderButton(video.watchUrl, onOpenUrl) },
                )
            }
        }

        item(key = "jm-header") {
            SectionHeader(
                title = jamendoLabel,
                actionLabel = stringResource(R.string.search_see_all),
                onAction = { onShowMore(SearchTab.Songs) },
            )
        }
        when {
            state.isSearching || jamendo == null -> item(key = "jm-loading") {
                Column { repeat(3) { SkeletonTrackRow() } }
            }
            jamendo is Outcome.Failure -> item(key = "jm-error") {
                SourceProblem(jamendo.error.message(), onRetry)
            }
            jamendo is Outcome.Success && jamendo.value.isEmpty() -> item(key = "jm-empty") {
                SourceNote(stringResource(R.string.search_source_empty, jamendoLabel))
            }
            jamendo is Outcome.Success -> {
                val songs = jamendo.value
                items(items = songs.take(UNIFIED_SECTION_LIMIT), key = { "jm-${it.id}" }) { track ->
                    TrackRow(
                        title = track.title,
                        artist = "${track.artist} • $jamendoLabel",
                        artworkUrl = track.artworkUrl,
                        onClick = { onPlayTracks(songs, songs.indexOf(track)) },
                        trailing = {
                            Row {
                                OpenProviderButton(track.webUrl, onOpenUrl)
                                TrackMenuButton(track)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
    )
}

@Composable
private fun SourceProblem(message: String, onRetry: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

/** Shows an error with retry, an empty state, or the list, depending on the outcome of one category. */
@Composable
private fun <T> ResultList(
    outcome: Outcome<List<T>>,
    query: String,
    onRetry: () -> Unit,
    key: (T) -> Any,
    row: @Composable (T) -> Unit,
) {
    when (outcome) {
        is Outcome.Failure -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ErrorState(message = outcome.error.message(), onRetry = onRetry)
        }
        is Outcome.Success -> {
            if (outcome.value.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = stringResource(R.string.search_empty_title, query),
                        message = stringResource(R.string.search_empty_message),
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                    items(items = outcome.value, key = key) { item -> row(item) }
                }
            }
        }
    }
}

private fun SearchTab.labelRes(): Int = when (this) {
    SearchTab.All -> R.string.tab_all
    SearchTab.Songs -> R.string.tab_songs
    SearchTab.Artists -> R.string.tab_artists
    SearchTab.Albums -> R.string.tab_albums
    SearchTab.Playlists -> R.string.tab_playlists
    SearchTab.YouTube -> R.string.tab_youtube
}
