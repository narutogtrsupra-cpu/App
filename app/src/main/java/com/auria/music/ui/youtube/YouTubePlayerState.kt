package com.auria.music.ui.youtube

/** Why the official YouTube player could not play a video. */
enum class PlayerFailure {
    /** The video id is malformed. */
    InvalidVideo,
    /** YouTube's HTML5 player hit an error (code 5). */
    PlayerError,
    /** Deleted, private or otherwise not found (code 100). */
    Unavailable,
    /** The owner does not allow embedding, or it is restricted for this viewer, e.g. by region (101/150). */
    EmbeddingRestricted,
    /** YouTube did not accept the embedding app's identity (153). */
    MissingReferrer,
    /** The player page itself could not be loaded (no network). */
    LoadFailed,
    /** The player never reported ready. */
    Timeout,
}

sealed interface PlayerState {
    data object Loading : PlayerState
    data object Ready : PlayerState
    data class Failed(val reason: PlayerFailure) : PlayerState
}

sealed interface PlayerEvent {
    data object Ready : PlayerEvent
    /** An error code from the YouTube IFrame Player API. */
    data class Error(val code: Int) : PlayerEvent
    data object PageLoadFailed : PlayerEvent
    data object TimedOut : PlayerEvent
    data object Retry : PlayerEvent
}

/** Maps the documented IFrame Player API error codes. Unknown codes are a generic player error. */
fun failureForErrorCode(code: Int): PlayerFailure = when (code) {
    2 -> PlayerFailure.InvalidVideo
    5 -> PlayerFailure.PlayerError
    100 -> PlayerFailure.Unavailable
    101, 150 -> PlayerFailure.EmbeddingRestricted
    153 -> PlayerFailure.MissingReferrer
    else -> PlayerFailure.PlayerError
}

/** State machine for the player: Loading, then Ready or Failed; Retry goes from Failed back to Loading. */
fun reducePlayerState(state: PlayerState, event: PlayerEvent): PlayerState = when (event) {
    PlayerEvent.Ready -> if (state is PlayerState.Loading) PlayerState.Ready else state
    is PlayerEvent.Error -> PlayerState.Failed(failureForErrorCode(event.code))
    // A load or timeout problem after the player already reported ready is not shown over working video.
    PlayerEvent.PageLoadFailed -> if (state is PlayerState.Ready) state else PlayerState.Failed(PlayerFailure.LoadFailed)
    PlayerEvent.TimedOut -> if (state is PlayerState.Loading) PlayerState.Failed(PlayerFailure.Timeout) else state
    PlayerEvent.Retry -> if (state is PlayerState.Failed) PlayerState.Loading else state
}

internal val VideoIdPattern = Regex("^[A-Za-z0-9_-]{11}$")

/**
 * The page that hosts YouTube's official IFrame Player. It is loaded with [packageName] as its base URL so
 * YouTube sees the app's identity as the embedding origin (without it the player shows error 153).
 * Only the documented IFrame Player API is used. The native fullscreen button is off (fs=0) because
 * the app provides its own expand control.
 */
internal fun playerHtml(videoId: String, packageName: String): String {
    require(VideoIdPattern.matches(videoId)) { "Invalid video id" }
    require(packageName.all { it.isLetterOrDigit() || it == '.' || it == '_' }) { "Invalid package name" }
    return """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>html,body{margin:0;height:100%;background:#000;overflow:hidden}#p{width:100%;height:100%}</style>
        </head><body><div id="p"></div>
        <script src="https://www.youtube.com/iframe_api"></script>
        <script>
        function onYouTubeIframeAPIReady() {
          new YT.Player('p', {
            videoId: '$videoId', width: '100%', height: '100%',
            playerVars: { playsinline: 1, rel: 0, fs: 0, origin: 'https://$packageName' },
            events: {
              onReady: function () { AuriaPlayer.onReady(); },
              onError: function (e) { AuriaPlayer.onError(e.data); }
            }
          });
        }
        </script></body></html>
    """.trimIndent()
}
