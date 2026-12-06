package com.auria.music.ui.screens.explore

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.R
import com.auria.music.domain.model.Track
import com.auria.music.ui.common.message
import com.auria.music.ui.components.EmptyState
import com.auria.music.ui.components.ErrorState
import com.auria.music.ui.components.OpenProviderButton
import com.auria.music.ui.components.SkeletonTrackRow
import com.auria.music.ui.components.TrackRow
import com.auria.music.ui.library.TrackMenuButton
import com.auria.music.ui.theme.Spacing

@Composable
fun GenreScreen(
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GenreViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val error = state.error

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = Genres.labelFor(viewModel.tag),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        when {
            state.isLoading -> Column { repeat(8) { SkeletonTrackRow() } }
            error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(message = error.message(), onRetry = viewModel::load)
            }
            state.tracks.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Rounded.MusicOff,
                    title = stringResource(R.string.genre_empty_title),
                    message = stringResource(R.string.genre_empty_message),
                )
            }
            else -> LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                items(items = state.tracks, key = { it.id }) { track ->
                    TrackRow(
                        title = track.title,
                        artist = track.artist,
                        artworkUrl = track.artworkUrl,
                        onClick = { onPlayTracks(state.tracks, state.tracks.indexOf(track)) },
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
