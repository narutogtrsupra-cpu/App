package com.auria.music.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.auria.music.ui.theme.ThemeSettingsViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.ui.lyrics.LyricsSheet
import com.auria.music.R
import com.auria.music.domain.model.RepeatMode
import com.auria.music.ui.common.formatDuration
import com.auria.music.ui.components.ArtworkImage
import com.auria.music.ui.components.OpenProviderButton
import com.auria.music.ui.components.bounceClick
import com.auria.music.ui.library.TrackMenuButton
import com.auria.music.ui.theme.Spacing
import com.auria.music.ui.theme.auria

private enum class PlayerSheet { Queue, Speed, Sleep, Equalizer, Lyrics }

/**
 * Full-screen player. It slides over the whole app (see MainScreen).
 *
 * Gestures: swipe the artwork left/right for next/previous; drag the top bar down to close.
 * The position is read only inside [SeekBar], so the ticking clock recomposes just that part.
 */
@Composable
fun FullPlayerScreen(
    viewModel: PlayerViewModel,
    onCollapse: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sleepRemaining by viewModel.sleepRemainingMs.collectAsStateWithLifecycle()
    val position = viewModel.positionMs.collectAsStateWithLifecycle()
    val liked by viewModel.isCurrentLiked.collectAsStateWithLifecycle()
    val equalizerViewModel: EqualizerViewModel = hiltViewModel()
    val eqState by equalizerViewModel.state.collectAsStateWithLifecycle()
    val themeViewModel: ThemeSettingsViewModel = hiltViewModel()
    val prefs by themeViewModel.preferences.collectAsStateWithLifecycle()
    val track = state.currentTrack

    // The queue can be emptied from the queue sheet; there is nothing left to show then.
    if (track == null) {
        LaunchedEffect(Unit) { onCollapse() }
        return
    }

    var sheet by remember { mutableStateOf<PlayerSheet?>(null) }
    val background = MaterialTheme.colorScheme.background
    val themeAccent = MaterialTheme.colorScheme.primary
    // Read as State and only used inside the draw lambda below, so the 600 ms color animation
    // redraws the background without recomposing the whole player.
    val artworkAccent = rememberArtworkColor(track.artworkUrl, prefs.artworkColors, themeAccent)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(artworkAccent.value.copy(alpha = 0.30f), background, background)))
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        TopBar(
            webUrl = track.webUrl,
            onCollapse = onCollapse,
            onOpenUrl = onOpenUrl,
        )

        // Artwork takes whatever height is left and stays square.
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl),
            contentAlignment = Alignment.Center,
        ) {
            val side = minOf(maxWidth, maxHeight)
            val artworkScale by animateFloatAsState(
                targetValue = if (state.isPlaying) 1f else 0.88f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                label = "artworkScale",
            )
            SwipeableArtwork(
                onNext = viewModel::next,
                onPrevious = viewModel::previous,
                modifier = Modifier
                    .size(side)
                    .graphicsLayer {
                        scaleX = artworkScale
                        scaleY = artworkScale
                    },
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(350)) },
                    label = "artworkChange",
                ) { shownTrack ->
                    ArtworkImage(
                        url = shownTrack.artworkUrl,
                        modifier = Modifier.size(side),
                        shape = MaterialTheme.shapes.extraLarge,
                        contentDescription = shownTrack.title,
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.lg))
        Row(
            modifier = Modifier.padding(start = Spacing.xl, end = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
        
            }
            IconButton(onClick = viewModel::toggleCurrentLiked) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(if (liked) R.string.cd_unlike else R.string.cd_like),
                    tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                )
            }
            TrackMenuButton(track)
        }

        SeekBar(
            position = position,
            durationMs = track.durationMs,
            onSeek = viewModel::seekTo,
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        )

        Controls(
            isPlaying = state.isPlaying,
            isBuffering = state.isBuffering,
            shuffle = state.shuffleEnabled,
            repeat = state.repeatMode,
            onShuffle = viewModel::toggleShuffle,
            onPrevious = viewModel::previous,
            onPlayPause = viewModel::togglePlayPause,
            onNext = viewModel::next,
            onRepeat = viewModel::cycleRepeatMode,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.sm, vertical = Spacing.lg),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UtilityButton(
                label = if (state.speed != 1f) formatSpeed(state.speed) else null,
                icon = Icons.Rounded.Speed,
                description = stringResource(R.string.cd_playback_speed),
                active = state.speed != 1f,
                onClick = { sheet = PlayerSheet.Speed },
            )
            UtilityButton(
                label = sleepRemaining?.let { formatDuration(it) },
                icon = Icons.Rounded.Bedtime,
                description = stringResource(R.string.cd_sleep_timer),
                active = sleepRemaining != null,
                onClick = { sheet = PlayerSheet.Sleep },
            )
            UtilityButton(
                label = null,
                icon = Icons.Rounded.Equalizer,
                description = stringResource(R.string.cd_equalizer),
                active = eqState.enabled,
                onClick = { sheet = PlayerSheet.Equalizer },
            )
            UtilityButton(
                label = null,
                icon = Icons.Rounded.Lyrics,
                description = stringResource(R.string.cd_lyrics),
                active = false,
                onClick = { sheet = PlayerSheet.Lyrics },
            )
            UtilityButton(
                label = null,
                icon = Icons.Rounded.QueueMusic,
                description = stringResource(R.string.cd_queue),
                active = false,
                onClick = { sheet = PlayerSheet.Queue },
            )
        }
    }

    when (sheet) {
        PlayerSheet.Queue -> QueueSheet(
            state = state,
            onJump = viewModel::skipToIndex,
            onRemove = viewModel::removeFromQueue,
            onDismiss = { sheet = null },
        )
        PlayerSheet.Speed -> SpeedSheet(
            currentSpeed = state.speed,
            onSelect = viewModel::setSpeed,
            onDismiss = { sheet = null },
        )
        PlayerSheet.Sleep -> SleepTimerSheet(
            remainingMs = sleepRemaining,
            onStart = viewModel::startSleepTimer,
            onCancel = viewModel::cancelSleepTimer,
            onDismiss = { sheet = null },
        )
        PlayerSheet.Equalizer -> EqualizerSheet(
            viewModel = equalizerViewModel,
            onDismiss = { sheet = null },
        )
        PlayerSheet.Lyrics -> LyricsSheet(
            track = track,
            onDismiss = { sheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun TopBar(
    webUrl: String?,
    onCollapse: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val currentCollapse by rememberUpdatedState(onCollapse)
    val threshold = with(LocalDensity.current) { 56.dp.toPx() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = Spacing.sm)
            // Dragging the bar downwards closes the player.
            .pointerInput(threshold) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total > threshold) currentCollapse() },
                    onVerticalDrag = { _, delta -> total += delta },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCollapse) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.cd_collapse_player),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(32.dp),
            )
        }
        Text(
            text = stringResource(R.string.player_now_playing),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        // Keeps the title centred when there is no link button.
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            OpenProviderButton(url = webUrl, onOpenUrl = onOpenUrl)
        }
    }
}

/** Horizontal swipe: left = next track, right = previous track. */
@Composable
private fun SwipeableArtwork(
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val currentNext by rememberUpdatedState(onNext)
    val currentPrevious by rememberUpdatedState(onPrevious)
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    Box(
        modifier = modifier.pointerInput(threshold) {
            var total = 0f
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = {
                    when {
                        total < -threshold -> currentNext()
                        total > threshold -> currentPrevious()
                    }
                },
                onHorizontalDrag = { _, delta -> total += delta },
            )
        },
    ) {
        content()
    }
}

/**
 * Slider plus time labels. The only composable that reads the ticking [position], so
 * the rest of the player does not recompose while a song plays.
 */
@Composable
private fun SeekBar(
    position: State<Long>,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val current = position.value
    val fraction = if (durationMs > 0) (current.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val shownMs = if (dragging) (dragFraction * durationMs).toLong() else current

    Column(modifier = modifier) {
        Slider(
            value = if (dragging) dragFraction else fraction,
            onValueChange = {
                dragging = true
                dragFraction = it
            },
            onValueChangeFinished = {
                onSeek((dragFraction * durationMs).toLong())
                dragging = false
            },
            enabled = durationMs > 0,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration(shownMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatDuration(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Controls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    shuffle: Boolean,
    repeat: RepeatMode,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
) {
    val active = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onShuffle) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(if (shuffle) R.string.cd_shuffle_on else R.string.cd_shuffle_off),
                tint = if (shuffle) active else inactive,
            )
        }
        IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.cd_previous),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(36.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(72.dp)
                .bounceClick(pressedScale = 0.92f, onClick = onPlayPause)
                .clip(CircleShape)
                .background(MaterialTheme.auria.buttonGradient),
            contentAlignment = Alignment.Center,
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(32.dp),
                )
            } else {
                Crossfade(targetState = isPlaying, animationSpec = tween(180), label = "playPause") { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (playing) R.string.cd_pause else R.string.cd_play),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }
        IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.cd_next),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(36.dp),
            )
        }
        IconButton(onClick = onRepeat) {
            Icon(
                imageVector = if (repeat == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = stringResource(
                    when (repeat) {
                        RepeatMode.Off -> R.string.cd_repeat_off
                        RepeatMode.All -> R.string.cd_repeat_all
                        RepeatMode.One -> R.string.cd_repeat_one
                    },
                ),
                tint = if (repeat != RepeatMode.Off) active else inactive,
            )
        }
    }
}

/** Small icon button with an optional text label next to it (speed value, timer countdown). */
@Composable
private fun UtilityButton(
    label: String?,
    icon: ImageVector,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .clip(CircleShape)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(imageVector = icon, contentDescription = description, tint = tint)
        if (label != null) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = tint)
        }
    }
}
