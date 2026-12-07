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
    /**
     * Google closed the sheet almost immediately. A person cannot cancel that fast, and Credential Manager
     * is known to report some Google Cloud setup problems this way. Best-effort, see QUICK_CANCEL_MS.
     */
    data object CancelledQuickly : SignInResult
    /** The device had no working internet connection. */
    data object NoInternet : SignInResult
    /** Google's sign-in service is missing, outdated or not supported on this device. */
    data object ProviderUnavailable : SignInResult
    /** The request was interrupted; trying again usually works. */
    data object Interrupted : SignInResult
    data object Failed : SignInResult
}

/**
 * Facts the app knows about its own Google sign-in setup, shown to the user so they can compare them with
 * Google Cloud Console. Contains no secrets: the package name, the public fingerprint of the signing certificate
 * and the (non-secret) Cloud project number taken from the Web client ID.
 */
data class SignInDiagnostics(
    val packageName: String,
    /** SHA-1 of the signing certificate as "AA:BB:...", or null if it could not be read. */
    val signingSha1: String?,
    val webClientIdSet: Boolean,
    /** Digits before the first "-" of the Web client ID, or null when it is missing or oddly shaped. */
    val projectNumber: String?,
    /** True for a debug build, whose signing key is not stable between builds. */
    val isDebugBuild: Boolean,
    val androidApi: Int,
)

/** Outcome of asking Google for permission to read the user's YouTube data. */
/** Why the optional YouTube channel lookup failed although Google granted access. */
enum class YouTubeProblem { NoInternet, ApiNotEnabled, KeyProblem, QuotaExceeded, Other }

/**
 * The saved state of the optional YouTube connection. [Connected] means Google granted read-only access.
 * Whether Auria could then read the channel is separate: a lookup that fails sets [Connected.problem] and
 * does not undo the connection.
 */
sealed interface YouTubeConnection {
    data object Disconnected : YouTubeConnection
    data class Connected(val channel: YouTubeChannel?, val problem: YouTubeProblem? = null) : YouTubeConnection
}

sealed interface YouTubeAccess {
    /** Permission exists; [token] is a short-lived (about one hour) access token held in memory only. */
    data class Granted(val token: String) : YouTubeAccess
    /** Google needs to show its consent screen first; launch [intentSender]. */
    data class NeedsConsent(val intentSender: IntentSender) : YouTubeAccess
    /** The device could not reach Google while asking for access. */
    data object NoInternet : YouTubeAccess
    data object Failed : YouTubeAccess
}
