package com.auria.music.domain.repository

import android.app.Activity
import android.content.Intent
import com.auria.music.domain.model.SignInDiagnostics
import com.auria.music.domain.model.SignInResult
import com.auria.music.domain.model.UserProfile
import com.auria.music.domain.model.YouTubeAccess
import com.auria.music.domain.model.YouTubeChannel
import kotlinx.coroutines.flow.Flow

/** Google sign-in state and the optional, read-only YouTube connection. */
interface AccountRepository {
    /** False when GOOGLE_WEB_CLIENT_ID is not set; sign-in then reports NotConfigured. */
    val isGoogleConfigured: Boolean

    /** What this build knows about its Google sign-in setup. Safe to show: it holds no secrets. */
    fun diagnostics(): SignInDiagnostics

    /** The signed-in user, or null for guests. Persisted across launches. */
    val profile: Flow<UserProfile?>

    /** The connected YouTube channel, or null if the user has not connected YouTube. */
    val youTubeChannel: Flow<YouTubeChannel?>

    /** Shows Google's account sheet. Needs an [Activity] to host that sheet. Never throws for ordinary failures. */
    suspend fun signIn(activity: Activity): SignInResult

    /** Clears the Google session and all stored profile data; the app continues as a guest. */
    suspend fun signOut()

    /** Asks for read-only YouTube access. Silent if the user already granted it. */
    suspend fun requestYouTubeAccess(): YouTubeAccess

    /** Reads the result of Google's consent screen (the data of the activity result). */
    suspend fun completeYouTubeAccess(data: Intent?): YouTubeAccess

    suspend fun saveYouTubeChannel(channel: YouTubeChannel)

    /** Forgets the connected channel locally. Access can also be revoked at myaccount.google.com/permissions. */
    suspend fun disconnectYouTube()
}
