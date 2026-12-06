package com.auria.music.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.auria.music.domain.model.PlaybackError
import com.auria.music.domain.model.PlaybackState
import com.auria.music.domain.model.RepeatMode
import com.auria.music.domain.model.Track
import com.auria.music.domain.playback.PlayerController
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Connects the UI to [PlaybackService] through a Media3 [MediaController] and mirrors the
 * player's state into [state] and [positionMs].
 *
 * The connection is asynchronous, so commands issued before it is ready are queued and run as
 * soon as it connects. The queue is rebuilt from the session's media items, so reopening the
 * app while music is playing shows the correct song and queue.
 */
@Singleton
class Media3PlayerController @Inject constructor(
    @ApplicationContext private val context: Context,
) : PlayerController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    override val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _errors = MutableSharedFlow<PlaybackError>(extraBufferCapacity = 4)
    override val errors: SharedFlow<PlaybackError> = _errors.asSharedFlow()

    private var controller: MediaController? = null
    private var connecting = false
    private val pending = ArrayDeque<(MediaController) -> Unit>()
    private var ticker: Job? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncState(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _errors.tryEmit(error.toPlaybackError())
        }
    }

    init {
        // Connect right away so a service that is already playing is picked up.
        connect()
    }

    // ---- PlayerController ----

    override fun playQueue(tracks: List<Track>, startIndex: Int) {
        val startId = tracks.getOrNull(startIndex)?.id
        val playable = windowAround(tracks, startIndex).mapNotNull { track -> track.toMediaItem()?.let { track.id to it } }
        if (playable.isEmpty()) {
            _errors.tryEmit(PlaybackError.Unknown)
            return
        }
        val start = playable.indexOfFirst { it.first == startId }.coerceAtLeast(0)
        withController { player ->
            player.setMediaItems(playable.map { it.second }, start, 0L)
            player.prepare()
            player.play()
        }
    }

    /**
     * A queue is capped at [MAX_QUEUE] songs, centered on the song that was tapped, so a device
     * library of thousands of files does not make every player update slow.
     */
    private fun windowAround(tracks: List<Track>, startIndex: Int): List<Track> {
        if (tracks.size <= MAX_QUEUE) return tracks
        val from = (startIndex - MAX_QUEUE / 4).coerceIn(0, tracks.size - MAX_QUEUE)
        return tracks.subList(from, from + MAX_QUEUE)
    }

    override fun play() = withController { player ->
        when (player.playbackState) {
            Player.STATE_IDLE -> player.prepare() // recover after an error
            Player.STATE_ENDED -> player.seekToDefaultPosition(0) // replay from the first track
        }
        player.play()
    }

    override fun pause() = withController { it.pause() }

    override fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    override fun next() = withController { it.seekToNextMediaItem() }

    /** Media3 restarts the current track if it has played more than a few seconds, else goes back. */
    override fun previous() = withController { it.seekToPrevious() }

    override fun seekTo(positionMs: Long) {
        _positionMs.value = positionMs.coerceAtLeast(0L)
        withController { it.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    override fun skipToIndex(index: Int) = withController { player ->
        if (index in 0 until player.mediaItemCount) {
            player.seekTo(index, 0L)
            player.play()
        }
    }

    override fun removeFromQueue(index: Int) = withController { player ->
        if (index in 0 until player.mediaItemCount) player.removeMediaItem(index)
    }

    override fun toggleShuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    override fun cycleRepeatMode() = withController { player ->
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    override fun setSpeed(speed: Float) = withController { it.setPlaybackSpeed(speed.coerceIn(0.25f, 3f)) }

    // ---- connection ----

    private fun withController(block: (MediaController) -> Unit) {
        val connected = controller
        if (connected != null) {
            block(connected)
        } else {
            pending.addLast(block)
            connect()
        }
    }

    private fun connect() {
        if (connecting || controller != null) return
        connecting = true
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                connecting = false
                try {
                    val connected = future.get()
                    controller = connected
                    connected.addListener(listener)
                    syncState(connected)
                    while (pending.isNotEmpty()) pending.removeFirst()(connected)
                } catch (e: Exception) {
                    // The service could not be reached. Drop queued commands and tell the user;
                    // the next command tries to connect again.
                    pending.clear()
                    _errors.tryEmit(PlaybackError.Unknown)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    // ---- state mirroring ----

    private fun syncState(player: Player) {
        val count = player.mediaItemCount
        val playing = player.playWhenReady &&
            (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)

        _state.value = PlaybackState(
            queue = List(count) { player.getMediaItemAt(it).toTrack() },
            currentIndex = if (count == 0) -1 else player.currentMediaItemIndex,
            isPlaying = playing,
            isBuffering = playing && player.playbackState == Player.STATE_BUFFERING,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = when (player.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.All
                Player.REPEAT_MODE_ONE -> RepeatMode.One
                else -> RepeatMode.Off
            },
            speed = player.playbackParameters.speed,
        )
        _positionMs.value = player.currentPosition.coerceAtLeast(0L)

        if (playing) startTicker() else stopTicker()
    }

    /** Polls the position while playing; stopped when paused so an idle app does no work. */
    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                delay(POSITION_POLL_MS)
                controller?.let { _positionMs.value = it.currentPosition.coerceAtLeast(0L) }
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    private fun PlaybackException.toPlaybackError(): PlaybackError = when (errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> PlaybackError.Network

        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES -> PlaybackError.UnsupportedFormat

        else -> PlaybackError.Unknown
    }

    private companion object {
        const val POSITION_POLL_MS = 250L
        const val MAX_QUEUE = 500
    }
}
