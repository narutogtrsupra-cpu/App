package com.auria.music.ui.youtube

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.auria.music.R
import com.auria.music.ui.components.ArtworkImage
import com.auria.music.ui.theme.Spacing
import kotlinx.coroutines.delay

package com.auria.music.ui.youtube

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.auria.music.R
import com.auria.music.ui.theme.Spacing

/**
 * Plays a YouTube video in YouTube's own embedded player (the official IFrame Player), inside a WebView.
 *
 * This is the only way Auria plays YouTube content: the official player, unmodified, shown to the user.
 * It plays in the foreground only. When the app leaves the screen the dialog closes and the page is
 * destroyed, so no audio continues in the background. YouTube audio never goes through Auria's own
 * player, queue, equalizer, downloads or media notification, and the screen says so.
 *
 * The player's own controls (play, pause, seek, quality, captions) are YouTube's. Auria adds the title,
 * channel, loading and error states, an expand toggle and an Open in YouTube fallback.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayerDialog(
    videoId: String,
    title: String,
    channelTitle: String?,
    thumbnailUrl: String?,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    if (!VideoIdPattern.matches(videoId)) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) onDismiss()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val packageName = LocalContext.current.packageName
    var state by remember(videoId) { mutableStateOf<PlayerState>(PlayerState.Loading) }
    var attempt by remember(videoId) { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val watchUrl = "https://www.youtube.com/watch?v=$videoId"

    fun send(event: PlayerEvent) {
        state = reducePlayerState(state, event)
    }

    // The player must report ready within a reasonable time, otherwise the error state offers a retry.
    LaunchedEffect(videoId, attempt) {
        delay(LOAD_TIMEOUT_MS)
        send(PlayerEvent.TimedOut)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (expanded) Modifier.fillMaxHeight() else Modifier.padding(horizontal = Spacing.md)),
            shape = if (expanded) RectangleShape else MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .then(if (expanded) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
                    .padding(bottom = Spacing.sm),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.lg, end = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.youtube_player_heading),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = stringResource(
                                if (expanded) R.string.cd_collapse_player else R.string.cd_expand_player,
                            ),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }

                // The player area: always 16:9 and full width, so it is as large as the screen allows.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black),
                ) {
                    val current = state
                    if (current !is PlayerState.Failed) {
                        key(attempt) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { context ->
                                    WebView(context).apply {
                                        setBackgroundColor(AndroidColor.BLACK)
                                        settings.javaScriptEnabled = true // required by the YouTube player
                                        settings.domStorageEnabled = true
                                        settings.mediaPlaybackRequiresUserGesture = true
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        addJavascriptInterface(
                                            PlayerBridge(this) { event -> send(event) },
                                            "AuriaPlayer",
                                        )
                                        webViewClient = object : WebViewClient() {
                                            override fun onReceivedError(
                                                view: WebView,
                                                request: WebResourceRequest,
                                                error: WebResourceError,
                                            ) {
                                                if (request.isForMainFrame) send(PlayerEvent.PageLoadFailed)
                                            }

                                            // Keep the page on YouTube; anything else is not opened here.
                                            override fun shouldOverrideUrlLoading(
                                                view: WebView,
                                                request: WebResourceRequest,
                                            ): Boolean {
                                                if (!request.isForMainFrame) return false
                                                val host = request.url.host.orEmpty()
                                                return !(host == "youtube.com" || host.endsWith(".youtube.com"))
                                            }
                                        }
                                        loadDataWithBaseURL(
                                            "https://$packageName",
                                            playerHtml(videoId, packageName),
                                            "text/html",
                                            "utf-8",
                                            null,
                                        )
                                    }
                                },
                                onRelease = { webView ->
                                    webView.stopLoading()
                                    webView.removeJavascriptInterface("AuriaPlayer")
                                    webView.loadUrl("about:blank")
                                    webView.destroy()
                                },
                            )
                        }
                    }
                    when (current) {
                        PlayerState.Loading -> {
                            ArtworkImage(
                                url = thumbnailUrl,
                                modifier = Modifier.fillMaxSize(),
                                shape = RectangleShape,
                            )
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        }
                        PlayerState.Ready -> Unit
                        is PlayerState.Failed -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(Spacing.lg),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(current.reason.messageRes()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                if (current.reason.canRetry()) {
                                    TextButton(onClick = {
                                        send(PlayerEvent.Retry)
                                        attempt++
                                    }) { Text(stringResource(R.string.action_retry)) }
                                }
                                TextButton(onClick = { onOpenUrl(watchUrl) }) {
                                    Text(stringResource(R.string.youtube_open))
                                }
                            }
                        }
                    }
                }

                // Title and channel, the same information a track row shows.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtworkImage(
                        url = thumbnailUrl,
                        modifier = Modifier.size(56.dp),
                        shape = MaterialTheme.shapes.small,
                    )
                    Spacer(Modifier.width(Spacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!channelTitle.isNullOrBlank()) {
                            Text(
                                text = channelTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.youtube_player_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onOpenUrl(watchUrl) }) {
                        Text(stringResource(R.string.youtube_open))
                    }
                }
            }
        }
    }
}

private const val LOAD_TIMEOUT_MS = 20_000L

private fun PlayerFailure.canRetry(): Boolean = when (this) {
    PlayerFailure.LoadFailed, PlayerFailure.Timeout, PlayerFailure.PlayerError -> true
    else -> false
}

private fun PlayerFailure.messageRes(): Int = when (this) {
    PlayerFailure.InvalidVideo -> R.string.youtube_fail_invalid
    PlayerFailure.PlayerError -> R.string.youtube_fail_player
    PlayerFailure.Unavailable -> R.string.youtube_fail_unavailable
    PlayerFailure.EmbeddingRestricted -> R.string.youtube_fail_restricted
    PlayerFailure.MissingReferrer -> R.string.youtube_fail_referrer
    PlayerFailure.LoadFailed -> R.string.youtube_player_failed
    PlayerFailure.Timeout -> R.string.youtube_fail_timeout
}

/** Receives the IFrame Player's events from the page. Methods run on a WebView thread, so they hop to the UI thread. */
private class PlayerBridge(
    private val view: WebView,
    private val onEvent: (PlayerEvent) -> Unit,
) {
    @JavascriptInterface fun onReady() { view.post { onEvent(PlayerEvent.Ready) } }

    @JavascriptInterface fun onError(code: Int) { view.post { onEvent(PlayerEvent.Error(code)) } }
}
