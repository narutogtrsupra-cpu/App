package com.auria.music.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.R
import com.auria.music.domain.model.Track
import com.auria.music.ui.components.ArtworkImage
import com.auria.music.ui.theme.Spacing

/** The "more" button next to a song. Opens the actions sheet hosted by the main shell. */
@Composable
fun TrackMenuButton(track: Track) {
    val onMore = LocalOnTrackMore.current
    IconButton(onClick = { onMore(track) }) {
        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.cd_more_options),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Bottom sheet for one song: like or unlike, add to a playlist (with a picker and "New playlist"),
 * open the provider page, and optionally remove it from the playlist being viewed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionsSheet(
    track: Track,
    viewModel: TrackActionsViewModel,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
) {
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val containing by remember(track.id) { viewModel.playlistIdsContaining(track.id) }
        .collectAsStateWithLifecycle(initialValue = emptySet())
    var picking by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    val liked = track.id in favoriteIds

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = Spacing.lg)) {
            if (!picking) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtworkImage(url = track.artworkUrl, modifier = Modifier.size(52.dp), shape = MaterialTheme.shapes.small)
                    Spacer(Modifier.width(Spacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SheetAction(
                    icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = stringResource(if (liked) R.string.action_unlike else R.string.action_like),
                    onClick = {
                        viewModel.toggleFavorite(track)
                        onDismiss()
                    },
                )
                SheetAction(
                    icon = Icons.Rounded.PlaylistAdd,
                    label = stringResource(R.string.action_add_to_playlist),
                    onClick = { picking = true },
                )
                if (onRemoveFromPlaylist != null) {
                    SheetAction(
                        icon = Icons.Rounded.Delete,
                        label = stringResource(R.string.action_remove_from_playlist),
                        onClick = {
                            onRemoveFromPlaylist()
                            onDismiss()
                        },
                    )
                }
                track.downloadUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    SheetAction(
                        icon = Icons.Rounded.Download,
                        label = stringResource(R.string.action_download),
                        onClick = {
                            onOpenUrl(url)
                            onDismiss()
                        },
                    )
                }
                track.webUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    SheetAction(
                        icon = Icons.Rounded.OpenInNew,
                        label = stringResource(R.string.action_open_page),
                        onClick = {
                            onOpenUrl(url)
                            onDismiss()
                        },
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.picker_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                )
                SheetAction(
                    icon = Icons.Rounded.Add,
                    label = stringResource(R.string.playlist_new),
                    onClick = { creating = true },
                )
                LazyColumn(verticalArrangement = Arrangement.Top) {
                    items(items = playlists, key = { it.id }) { playlist ->
                        val contained = playlist.id in containing
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.togglePlaylist(track, playlist, contained) }
                                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkImage(url = playlist.coverUrl, modifier = Modifier.size(44.dp), shape = MaterialTheme.shapes.small)
                            Spacer(Modifier.width(Spacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = pluralStringResource(R.plurals.song_count, playlist.trackCount, playlist.trackCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (contained) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        NameDialog(
            title = stringResource(R.string.playlist_new),
            confirmLabel = stringResource(R.string.playlist_create),
            onConfirm = { name ->
                viewModel.createPlaylistWith(track, name)
                creating = false
                onDismiss()
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(Spacing.lg))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
