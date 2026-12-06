package com.auria.music.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.auria.music.MainActivity
import com.auria.music.domain.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Owns the ExoPlayer and the MediaSession. Because playback lives in this foreground service,
 * music keeps playing with the screen off or the app in the background, and the system
 * provides the media notification, lock-screen controls and headset button handling from
 * the session automatically.
 *
 * Only sources whose terms allow background playback are played here (local files and
 * Jamendo's Creative Commons streams). YouTube is never played through this service.
 */
@AndroidEntryPoint
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    /** Equalizer and other audio effects; shared with the UI, attached to this player's audio session. */
    @Inject lateinit var equalizer: EqualizerManager

    /** Source of the "fade between songs" setting. */
    @Inject lateinit var settingsRepository: SettingsRepository

    private var fadeController: FadeController? = null

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        // DefaultDataSource plays http(s) streams through httpFactory and also content:// and file://
        // URIs, which is how music on the device is played.
        // Catalog stream URLs redirect between http and https, so allow cross-protocol redirects.
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(this).setDataSourceFactory(DefaultDataSource.Factory(this, httpFactory)))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pause when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_NETWORK) // keep CPU and Wi-Fi awake while streaming
            .build()

        equalizer.attach(player.audioSessionId)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                equalizer.attach(audioSessionId)
            }
        })

        fadeController = FadeController(player, settingsRepository).also { it.start() }

        // Tapping the notification reopens the app.
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    /** Swiping the app away stops playback only when nothing is playing, so music is not cut off. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        fadeController?.release()
        fadeController = null
        equalizer.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
