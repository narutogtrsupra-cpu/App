package com.auria.music.ui.library

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.R
import com.auria.music.domain.model.Track
import com.auria.music.ui.components.AuriaChip
import com.auria.music.ui.components.EmptyState
import com.auria.music.ui.components.MediaRow
import com.auria.music.ui.components.PrimaryButton
import com.auria.music.ui.components.SecondaryButton
import com.auria.music.ui.components.SkeletonTrackRow
import com.auria.music.ui.components.TrackRow
import com.auria.music.ui.theme.Spacing

private enum class LibraryTab { Liked, Playlists, Device }

@Composable
fun LibraryScreen(
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlaylistClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CollectLibraryMessages(viewModel.messages)

    var tab by rememberSaveable { mutableStateOf(LibraryTab.Liked) }
    var creating by rememberSaveable { mutableStateOf(false) }

    // Music on the device: the permission is asked only when this tab is opened.
    val context = LocalContext.current
    val localState by viewModel.localState.collectAsStateWithLifecycle()
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    fun hasAudioPermission() =
        ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        viewModel.refreshLocal(granted)
    }
    LaunchedEffect(tab) {
        if (tab == LibraryTab.Device) viewModel.refreshLocal(hasAudioPermission())
    }
    // Back from the system settings, or from saving a file in the browser: look again.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (tab == LibraryTab.Device) viewModel.refreshLocal(hasAudioPermission())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Text(
            text = stringResource(R.string.library_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg),
        )
        Spacer(Modifier.height(Spacing.md))
        Row(
            modifier = Modifier.padding(horizontal = Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            AuriaChip(
                label = stringResource(R.string.library_tab_liked),
                selected = tab == LibraryTab.Liked,
                onClick = { tab = LibraryTab.Liked },
            )
            AuriaChip(
                label = stringResource(R.string.library_tab_playlists),
                selected = tab == LibraryTab.Playlists,
                onClick = { tab = LibraryTab.Playlists },
            )
            AuriaChip(
                label = stringResource(R.string.library_tab_device),
                selected = tab == LibraryTab.Device,
                onClick = { tab = LibraryTab.Device },
            )
        }
        Spacer(Modifier.height(Spacing.sm))

        when {
            tab == LibraryTab.Device -> DeviceContent(
                state = localState,
                permissionDenied = permissionDenied,
                onAllow = { permissionLauncher.launch(audioPermission) },
                onOpenSettings = {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        )
                    } catch (e: Exception) {
                        // No settings app to open; the message above already explains what to do.
                    }
                },
                onRefresh = { viewModel.refreshLocal(hasAudioPermission()) },
                onPlayTracks = onPlayTracks,
            )
            !state.isLoaded -> Column { repeat(6) { SkeletonTrackRow() } }
            tab == LibraryTab.Liked -> LikedContent(state.favorites, onPlayTracks)
            else -> PlaylistsContent(state, onPlaylistClick, onNew = { creating = true })
        }
    }

    if (creating) {
        NameDialog(
            title = stringResource(R.string.playlist_new),
            confirmLabel = stringResource(R.string.playlist_create),
            onConfirm = {
                viewModel.createPlaylist(it)
                creating = false
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun LikedContent(
    tracks: List<Track>,
    onPlayTracks: (List<Track>, Int) -> Unit,
) {
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                icon = Icons.Rounded.Favorite,
                title = stringResource(R.string.library_empty_liked_title),
                message = stringResource(R.string.library_empty_liked_message),
            )
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
        item(key = "play_all") { PlayShuffleRow(tracks, onPlayTracks) }
        items(items = tracks, key = { it.id }) { track ->
            TrackRow(
                title = track.title,
                artist = track.artist,
                artworkUrl = track.artworkUrl,
                onClick = { onPlayTracks(tracks, tracks.indexOf(track)) },
                trailing = { TrackMenuButton(track) },
            )
        }
    }
}

@Composable
private fun PlaylistsContent(
    state: LibraryUiState,
    onPlaylistClick: (Long) -> Unit,
    onNew: () -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
        item(key = "new") {
            SecondaryButton(
                text = stringResource(R.string.playlist_new),
                onClick = onNew,
                leadingIcon = Icons.Rounded.Add,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            )
        }
        if (state.playlists.isEmpty()) {
            item(key = "empty") {
                Box(Modifier.fillMaxWidth().padding(top = Spacing.xl), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Rounded.QueueMusic,
                        title = stringResource(R.string.library_empty_playlists_title),
                        message = stringResource(R.string.library_empty_playlists_message),
                    )
                }
            }
        }
        items(items = state.playlists, key = { it.id }) { playlist ->
            MediaRow(
                title = playlist.name,
                subtitle = pluralStringResource(R.plurals.song_count, playlist.trackCount, playlist.trackCount),
                artworkUrl = playlist.coverUrl,
                onClick = { onPlaylistClick(playlist.id) },
            )
        }
    }
}

/** Play (in order) and Shuffle buttons shown above a list of songs. */
@Composable
fun PlayShuffleRow(
    tracks: List<Track>,
    onPlayTracks: (List<Track>, Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        PrimaryButton(
            text = stringResource(R.string.library_play),
            onClick = { onPlayTracks(tracks, 0) },
            leadingIcon = Icons.Rounded.PlayArrow,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            text = stringResource(R.string.library_shuffle),
            onClick = { onPlayTracks(tracks.shuffled(), 0) },
            leadingIcon = Icons.Rounded.Shuffle,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DeviceContent(
    state: LocalMusicState,
    permissionDenied: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
) {
    when (state) {
        LocalMusicState.Idle, LocalMusicState.Loading -> Column { repeat(6) { SkeletonTrackRow() } }

        LocalMusicState.NoPermission -> CenteredWithActions(
            icon = Icons.Rounded.PhoneAndroid,
            title = stringResource(R.string.device_permission_title),
            message = stringResource(
                if (permissionDenied) R.string.device_permission_denied else R.string.device_permission_message,
            ),
        ) {
            PrimaryButton(
                text = stringResource(R.string.device_allow),
                onClick = onAllow,
                modifier = Modifier.fillMaxWidth(),
            )
            if (permissionDenied) {
                SecondaryButton(
                    text = stringResource(R.string.device_open_settings),
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        LocalMusicState.Failed -> CenteredWithActions(
            icon = Icons.Rounded.PhoneAndroid,
            title = stringResource(R.string.device_failed_title),
            message = stringResource(R.string.device_failed_message),
        ) {
            SecondaryButton(
                text = stringResource(R.string.device_refresh),
                onClick = onRefresh,
                leadingIcon = Icons.Rounded.Refresh,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is LocalMusicState.Loaded -> {
            if (state.tracks.isEmpty()) {
                CenteredWithActions(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.device_empty_title),
                    message = stringResource(R.string.device_empty_message),
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.device_refresh),
                        onClick = onRefresh,
                        leadingIcon = Icons.Rounded.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
                    item(key = "play_all") { PlayShuffleRow(state.tracks, onPlayTracks) }
                    items(items = state.tracks, key = { it.id }) { track ->
                        TrackRow(
                            title = track.title,
                            artist = track.artist,
                            artworkUrl = track.artworkUrl,
                            onClick = { onPlayTracks(state.tracks, state.tracks.indexOf(track)) },
                            trailing = { TrackMenuButton(track) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredWithActions(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actions: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            EmptyState(icon = icon, title = title, message = message)
            actions()
        }
    }
}
