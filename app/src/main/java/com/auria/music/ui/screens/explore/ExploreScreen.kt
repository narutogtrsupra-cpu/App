package com.auria.music.ui.screens.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.R
import com.auria.music.domain.model.Track
import com.auria.music.ui.common.message
import com.auria.music.ui.components.ErrorState
import com.auria.music.ui.components.OpenProviderButton
import com.auria.music.ui.components.SectionHeader
import com.auria.music.ui.components.SkeletonTrackRow
import com.auria.music.ui.components.TrackRow
import com.auria.music.ui.components.bounceClick
import com.auria.music.ui.library.TrackMenuButton
import com.auria.music.ui.theme.Spacing

@Composable
fun ExploreScreen(
    onGenreClick: (Genre) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val charts by viewModel.charts.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = Spacing.lg, bottom = Spacing.xl),
    ) {
        item(key = "title") {
            Text(
                text = stringResource(R.string.explore_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = Spacing.lg),
            )
            Spacer(Modifier.height(Spacing.xl))
            SectionHeader(title = stringResource(R.string.explore_genres))
            Spacer(Modifier.height(Spacing.md))
        }

        // Two genre tiles per row.
        items(items = Genres.all.chunked(2), key = { row -> row.first().tag }) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg)
                    .padding(bottom = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                pair.forEach { genre ->
                    GenreTile(
                        genre = genre,
                        onClick = { onGenreClick(genre) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item(key = "charts_header") {
            Spacer(Modifier.height(Spacing.lg))
            SectionHeader(title = stringResource(R.string.explore_top_charts))
            Spacer(Modifier.height(Spacing.sm))
        }

        val error = charts.error
        when {
            charts.isLoading -> items(count = 5, key = { "chart_skeleton_$it" }) { SkeletonTrackRow() }
            error != null -> item(key = "charts_error") {
                ErrorState(message = error.message(), onRetry = viewModel::load)
            }
            else -> items(items = charts.tracks, key = { "chart_${it.id}" }) { track ->
                TrackRow(
                    title = track.title,
                    artist = track.artist,
                    artworkUrl = track.artworkUrl,
                    onClick = { onPlayTracks(charts.tracks, charts.tracks.indexOf(track)) },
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

@Composable
private fun GenreTile(
    genre: Genre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .bounceClick(pressedScale = 0.97f, onClick = onClick)
            .height(88.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Brush.linearGradient(listOf(genre.color, genre.color.copy(alpha = 0.55f))))
            .padding(Spacing.md),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(
            text = genre.label,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
    }
}
