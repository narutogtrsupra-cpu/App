package com.auria.music.data.account

import android.app.Activity
import android.content.Intent
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.auria.music.domain.model.SignInDiagnostics
import com.auria.music.domain.model.SignInResult
import com.auria.music.domain.model.UserProfile
import com.auria.music.domain.model.YouTubeAccess
import com.auria.music.domain.model.YouTubeChannel
import com.auria.music.domain.model.YouTubeConnection
import com.auria.music.domain.model.YouTubeProblem
import com.auria.music.domain.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory account store. The YouTube state is kept in real Preferences using the same keys and the same
 * restore function as the app, so "restart" tests exercise the production mapping.
 */
class FakeAccountRepository(
    val prefs: MutablePreferences = mutablePreferencesOf(),
) : AccountRepository {
    var nextAccess: YouTubeAccess = YouTubeAccess.Failed
    var consentResult: YouTubeAccess = YouTubeAccess.Failed

    private val changes = MutableStateFlow(0)

    override val isGoogleConfigured = true
    override fun diagnostics() = SignInDiagnostics("com.auria.music", null, true, null, false, 34)
    override val profile: Flow<UserProfile?> = MutableStateFlow(null)
    override val youTubeConnection: Flow<YouTubeConnection> = changes.map { prefs.toYouTubeConnection() }

    /** What the app would show right now, as if freshly restored from disk. */
    fun restored(): YouTubeConnection = prefs.toYouTubeConnection()

    override suspend fun signIn(activity: Activity): SignInResult = SignInResult.Failed
    override suspend fun signOut() = Unit
    override suspend fun requestYouTubeAccess(): YouTubeAccess = nextAccess
    override suspend fun completeYouTubeAccess(data: Intent?): YouTubeAccess = consentResult

    override suspend fun markYouTubeAuthorized() {
        prefs[YT_AUTHORIZED] = true
        changes.value++
    }

    override suspend fun saveYouTubeChannel(channel: YouTubeChannel) {
        prefs[YT_AUTHORIZED] = true
        prefs.remove(YT_PROBLEM)
        prefs[CHANNEL_TITLE] = channel.title
        val thumb = channel.thumbnailUrl
        if (thumb != null) prefs[CHANNEL_THUMB] = thumb else prefs.remove(CHANNEL_THUMB)
        changes.value++
    }

    override suspend fun setYouTubeChannelUnavailable(problem: YouTubeProblem?) {
        prefs[YT_AUTHORIZED] = true
        prefs.remove(CHANNEL_TITLE)
        prefs.remove(CHANNEL_THUMB)
        if (problem != null) prefs[YT_PROBLEM] = problem.name else prefs.remove(YT_PROBLEM)
        changes.value++
    }

    override suspend fun disconnectYouTube() {
        listOf(CHANNEL_TITLE, CHANNEL_THUMB, YT_AUTHORIZED, YT_PROBLEM).forEach { prefs.remove(it) }
        changes.value++
    }
}
