package com.auria.music.ui.library

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.auria.music.R
import com.auria.music.domain.model.Track
import kotlinx.coroutines.flow.Flow

/** Short confirmations shown as a snackbar after a library action. */
sealed interface LibraryMessage {
    data object Liked : LibraryMessage
    data object Unliked : LibraryMessage
    data object Failed : LibraryMessage
    data class AddedToPlaylist(val name: String) : LibraryMessage
    data class AlreadyInPlaylist(val name: String) : LibraryMessage
    data class RemovedFromPlaylist(val name: String) : LibraryMessage
    data class PlaylistCreated(val name: String) : LibraryMessage
}

fun LibraryMessage.text(resources: Resources): String = when (this) {
    LibraryMessage.Liked -> resources.getString(R.string.msg_liked)
    LibraryMessage.Unliked -> resources.getString(R.string.msg_unliked)
    LibraryMessage.Failed -> resources.getString(R.string.msg_library_failed)
    is LibraryMessage.AddedToPlaylist -> resources.getString(R.string.msg_added_to_playlist, name)
    is LibraryMessage.AlreadyInPlaylist -> resources.getString(R.string.msg_already_in_playlist, name)
    is LibraryMessage.RemovedFromPlaylist -> resources.getString(R.string.msg_removed_from_playlist, name)
    is LibraryMessage.PlaylistCreated -> resources.getString(R.string.msg_playlist_created, name)
}

/** Shows a snackbar message. Provided by the main shell so any screen can report something. */
val LocalShowMessage = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Opens the actions sheet (like, add to playlist...) for a song. Provided by the main shell. */
val LocalOnTrackMore = staticCompositionLocalOf<(Track) -> Unit> { {} }

/** Forwards a ViewModel's library messages to the shell's snackbar for as long as the caller is on screen. */
@Composable
fun CollectLibraryMessages(messages: Flow<LibraryMessage>) {
    val show = LocalShowMessage.current
    val resources = LocalContext.current.resources
    LaunchedEffect(messages) {
        messages.collect { show(it.text(resources)) }
    }
}
