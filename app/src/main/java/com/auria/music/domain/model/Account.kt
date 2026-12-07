package com.auria.music.domain.model

import android.content.IntentSender

/** The signed-in Google user. Only what Google's sign-in returns; no tokens are stored. */
data class UserProfile(
    val email: String,
    val displayName: String,
    val photoUrl: String?,
)

/** The user's own YouTube channel, shown after they connect their YouTube account. */
data class YouTubeChannel(
    val title: String,
    val thumbnailUrl: String?,
)

/** A YouTube search result. Plays only in the official embedded YouTube player. */
data class YouTubeVideo(
    val id: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String?,
    /** 0 when YouTube did not report a duration. */
    val durationMs: Long,
) {
    val watchUrl: String get() = "https://www.youtube.com/watch?v=$id"
}

sealed interface SignInResult {
    data class Success(val profile: UserProfile) : SignInResult
    /** The user closed the Google account sheet. Not an error. */
    data object Cancelled : SignInResult
    /** No Google account is available on this device. */
    data object NoAccount : SignInResult
    /** GOOGLE_WEB_CLIENT_ID was not provided when this build was made. */
    data object NotConfigured : SignInResult
    /**
     * Google refused the app's setup: the package name and signing SHA-1 are not registered for the OAuth
     * client, or the client ID is wrong. Recognised from Google's "[28444] Developer console is not set up
     * correctly" error, so it is best-effort.
     */
    data object SetupProblem : SignInResult
    data object Failed : SignInResult
}

/** Outcome of asking Google for permission to read the user's YouTube data. */
sealed interface YouTubeAccess {
    /** Permission exists; [token] is a short-lived (about one hour) access token held in memory only. */
    data class Granted(val token: String) : YouTubeAccess
    /** Google needs to show its consent screen first; launch [intentSender]. */
    data class NeedsConsent(val intentSender: IntentSender) : YouTubeAccess
    data object Failed : YouTubeAccess
}
