package com.auria.music.ui.screens.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.R
import com.auria.music.domain.model.Artist
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.UserProfile
import com.auria.music.ui.account.AccountAvatar
import com.auria.music.ui.common.message
import com.auria.music.ui.components.ArtistCard
import com.auria.music.ui.components.ErrorState
import com.auria.music.ui.components.MediaCard
import com.auria.music.ui.components.SectionHeader
import com.auria.music.ui.components.SkeletonBox
import com.auria.music.ui.components.SkeletonMediaCard
import com.auria.music.ui.components.TrackRow
import com.auria.music.ui.library.TrackMenuButton
import com.auria.music.ui.theme.Spacing
import java.time.LocalTime

private val CarouselPadding = PaddingValues(horizontal = Spacing.lg)
private val CarouselSpacing = Arrangement.spacedBy(Spacing.md)

@Composable
fun HomeScreen(
    onPlayTracks: (List<Track>, Int) -> Unit,
    onArtistClick: (Artist) -> Unit,
    profile: UserProfile?,
    onAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onRetry = viewModel::load,
        onPlayTracks = onPlayTracks,
        onArtistClick = onArtistClick,
        profile = profile,
        onAccountClick = onAccountClick,
        modifier = modifier,
    )
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onRetry: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onArtistClick: (Artist) -> Unit,
    profile: UserProfile?,
    onAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    if (error != null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            ErrorState(message = error.message(), onRetry = onRetry)
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = Spacing.lg, bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        item(key = "greeting") { Greeting(profile = profile, onAccountClick = onAccountClick) }

        if (state.isLoading) {
            item(key = "skeleton_carousel_1") { CarouselSkeleton() }
            item(key = "skeleton_carousel_2") { CarouselSkeleton() }
        } else {
            if (state.trending.isNotEmpty()) {
                item(key = "trending") {
                    TrackCarousel(
                        title = stringResource(R.string.home_trending),
                        tracks = state.trending,
                        onTrackClick = { track -> onPlayTracks(state.trending, state.trending.indexOf(track)) },
                    )
                }
            }
            if (state.artists.isNotEmpty()) {
                item(key = "artists") {
                    ArtistCarousel(
                        title = stringResource(R.string.home_popular_artists),
                        artists = state.artists,
                        onArtistClick = onArtistClick,
                    )
                }
            }
            if (state.recommended.isNotEmpty()) {
                item(key = "recommended_header") {
                    SectionHeader(title = stringResource(R.string.home_recommended))
                }
                items(
                    items = state.recommended.take(6),
                    key = { "recommended_${it.id}" },
                ) { track ->
                    TrackRow(
                        title = track.title,
                        artist = track.artist,
                        artworkUrl = track.artworkUrl,
                        onClick = { onPlayTracks(state.recommended, state.recommended.indexOf(track)) },
                        trailing = { TrackMenuButton(track) },
                    )
                }
            }
            if (state.newReleases.isNotEmpty()) {
                item(key = "new_releases") {
                    TrackCarousel(
                        title = stringResource(R.string.home_new_releases),
                        tracks = state.newReleases,
                        onTrackClick = { track -> onPlayTracks(state.newReleases, state.newReleases.indexOf(track)) },
                    )
                }
            }
            item(key = "credit") {
                Text(
                    text = stringResource(R.string.home_provider_credit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                )
            }
        }
    }
}

@Composable
private fun Greeting(profile: UserProfile?, onAccountClick: () -> Unit) {
    // Computed once per composition entry; a stale greeting after midnight is harmless.
    val greetingRes = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.lg, end = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(greetingRes),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.greeting_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AccountAvatar(profile = profile, onClick = onAccountClick)
    }
}

@Composable
private fun TrackCarousel(
    title: String,
    tracks: List<Track>,
    onTrackClick: (Track) -> Unit,
) {
    Column {
        SectionHeader(title = title)
        Spacer(Modifier.height(Spacing.md))
        LazyRow(
            contentPadding = CarouselPadding,
            horizontalArrangement = CarouselSpacing,
        ) {
            items(items = tracks, key = { it.id }) { track ->
                MediaCard(
                    title = track.title,
                    subtitle = track.artist,
                    artworkUrl = track.artworkUrl,
                    onClick = { onTrackClick(track) },
                )
            }
        }
    }
}

@Composable
private fun ArtistCarousel(
    title: String,
    artists: List<Artist>,
    onArtistClick: (Artist) -> Unit,
) {
    Column {
        SectionHeader(title = title)
        Spacer(Modifier.height(Spacing.md))
        LazyRow(
            contentPadding = CarouselPadding,
            horizontalArrangement = CarouselSpacing,
        ) {
            items(items = artists, key = { it.id }) { artist ->
                ArtistCard(
                    name = artist.name,
                    artworkUrl = artist.imageUrl,
                    onClick = { onArtistClick(artist) },
                )
            }
        }
    }
}

@Composable
private fun CarouselSkeleton() {
    Column {
        Box(modifier = Modifier.padding(horizontal = Spacing.lg)) {
            SkeletonBox(Modifier.fillMaxWidth(0.4f).height(22.dp))
        }
        Spacer(Modifier.height(Spacing.md))
        LazyRow(
            contentPadding = CarouselPadding,
            horizontalArrangement = CarouselSpacing,
            userScrollEnabled = false,
        ) {
            items(count = 4) { SkeletonMediaCard() }
        }
    }
}
