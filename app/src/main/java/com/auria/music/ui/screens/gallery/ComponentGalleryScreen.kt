package com.auria.music.ui.screens.gallery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.auria.music.ui.components.ArtistCard
import com.auria.music.ui.components.AuriaChip
import com.auria.music.ui.components.AuriaLoading
import com.auria.music.ui.components.AuriaLogo
import com.auria.music.ui.components.EmptyState
import com.auria.music.ui.components.EqualizerBars
import com.auria.music.ui.components.ErrorState
import com.auria.music.ui.components.MediaCard
import com.auria.music.ui.components.PrimaryButton
import com.auria.music.ui.components.SecondaryButton
import com.auria.music.ui.components.SectionHeader
import com.auria.music.ui.components.SkeletonMediaCard
import com.auria.music.ui.components.SkeletonTrackRow
import com.auria.music.ui.components.TrackRow
import com.auria.music.ui.theme.AccentColor
import com.auria.music.ui.theme.Spacing
import com.auria.music.domain.model.ThemeMode

/**
 * Developer-only screen that shows every Phase 3 component and lets you change the
 * theme live. Phase 5 replaces it as the start destination; it stays available for
 * debugging until the final release phase.
 */
@Composable
fun ComponentGalleryScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    amoled: Boolean,
    onAmoledChange: (Boolean) -> Unit,
    accent: AccentColor,
    onAccentChange: (AccentColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedChip by remember { mutableIntStateOf(0) }
    var currentTrack by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var showSkeleton by remember { mutableStateOf(true) }

    val chips = listOf("All", "Music", "Podcast", "Radio")
    // Artwork URLs are placeholders for testing image loading; null shows the fallback.
    val demoArtwork = listOf("https://picsum.photos/seed/auria1/300", "https://picsum.photos/seed/auria2/300", null, null)
    val demoTracks = listOf(
        "Midnight Drive" to "Neon Harbor",
        "Slow Bloom" to "Aster Vale",
        "Paper Planes" to "The Low Tide",
        "Afterglow" to "Kiro",
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AuriaLogo(logoSize = 56.dp)
                Spacer(Modifier.size(Spacing.md))
                Text(
                    text = "Auria components",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        item {
            SectionHeader(title = "Theme")
            Spacer(Modifier.height(Spacing.md))
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                items(ThemeMode.entries) { mode ->
                    AuriaChip(
                        label = mode.name,
                        selected = mode == themeMode,
                        onClick = { onThemeModeChange(mode) },
                    )
                }
            }
            Spacer(Modifier.height(Spacing.md))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "AMOLED black (dark mode)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Switch(checked = amoled, onCheckedChange = onAmoledChange)
            }
            Spacer(Modifier.height(Spacing.md))
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                items(AccentColor.entries) { option ->
                    val selected = option == accent
                    Spacer(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(option.primary)
                            .border(
                                border = BorderStroke(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                ),
                                shape = CircleShape,
                            )
                            .clickable { onAccentChange(option) },
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Buttons and chips")
            Spacer(Modifier.height(Spacing.md))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                PrimaryButton(text = "Play all", onClick = { isPlaying = true }, leadingIcon = Icons.Rounded.PlayArrow)
                SecondaryButton(text = "Shuffle", onClick = { isPlaying = !isPlaying })
            }
            Spacer(Modifier.height(Spacing.md))
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                items(chips.size) { index ->
                    AuriaChip(
                        label = chips[index],
                        selected = index == selectedChip,
                        onClick = { selectedChip = index },
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Cards",
                actionLabel = if (showSkeleton) "Show content" else "Show skeleton",
                onAction = { showSkeleton = !showSkeleton },
            )
            Spacer(Modifier.height(Spacing.md))
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                items(demoTracks.size) { index ->
                    if (showSkeleton) {
                        SkeletonMediaCard()
                    } else {
                        MediaCard(
                            title = demoTracks[index].first,
                            subtitle = demoTracks[index].second,
                            artworkUrl = demoArtwork[index],
                            onClick = { currentTrack = index },
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.lg))
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                items(demoTracks.size) { index ->
                    ArtistCard(
                        name = demoTracks[index].second,
                        artworkUrl = demoArtwork[index],
                        onClick = {},
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Track rows (tap to set current)")
            Spacer(Modifier.height(Spacing.sm))
            if (showSkeleton) {
                repeat(3) { SkeletonTrackRow() }
            } else {
                demoTracks.forEachIndexed { index, (title, artist) ->
                    TrackRow(
                        title = title,
                        artist = artist,
                        artworkUrl = demoArtwork[index],
                        onClick = { currentTrack = index },
                        isCurrent = index == currentTrack,
                        isPlaying = isPlaying,
                        onMoreClick = {},
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Indicators")
            Spacer(Modifier.height(Spacing.md))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EqualizerBars(animating = true)
                EqualizerBars(animating = false)
                AuriaLoading()
            }
        }

        item {
            EmptyState(
                icon = Icons.Rounded.SearchOff,
                title = "No results",
                message = "Try a different song, artist or album.",
            )
            ErrorState(message = "Check your connection and try again.", onRetry = {})
        }
    }
}
