package com.auria.music.ui.account

import androidx.annotation.StringRes
import com.auria.music.R

@StringRes
fun AuthMessage.messageRes(): Int = when (this) {
    AuthMessage.SignInCancelled -> R.string.auth_sign_in_cancelled
    AuthMessage.NoGoogleAccount -> R.string.auth_no_account
    AuthMessage.SignInFailed -> R.string.auth_sign_in_failed
    AuthMessage.GoogleNotConfigured -> R.string.auth_not_configured
    AuthMessage.GoogleSetupProblem -> R.string.auth_setup_problem
    AuthMessage.SignInCancelledQuickly -> R.string.auth_cancelled_quickly
    AuthMessage.SignInInterrupted -> R.string.auth_interrupted
    AuthMessage.GoogleUnavailable -> R.string.auth_provider_unavailable
    AuthMessage.SignedOut -> R.string.auth_signed_out
    AuthMessage.YouTubeConnected -> R.string.youtube_connected
    AuthMessage.YouTubeDenied -> R.string.youtube_denied
    AuthMessage.YouTubeFailed -> R.string.youtube_failed
    AuthMessage.YouTubeNoChannel -> R.string.youtube_no_channel
    AuthMessage.YouTubeConnectedUnverified -> R.string.youtube_connected_unverified
    AuthMessage.YouTubeRevoked -> R.string.youtube_problem_revoked
    AuthMessage.YouTubePermissionMissing -> R.string.youtube_problem_permission
    AuthMessage.YouTubeDisconnected -> R.string.youtube_disconnected
    AuthMessage.NoInternet -> R.string.error_no_internet
}
