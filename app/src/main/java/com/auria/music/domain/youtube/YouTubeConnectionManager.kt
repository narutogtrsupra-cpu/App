package com.auria.music.domain.youtube

import android.content.Intent
import android.content.IntentSender
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.YouTubeAccess
import com.auria.music.domain.model.YouTubeChannel
import com.auria.music.domain.model.YouTubeProblem
import com.auria.music.domain.repository.AccountRepository
import com.auria.music.domain.repository.YouTubeRepository
import javax.inject.Inject

/** What happened when the user tried to connect (or re-check) YouTube. */
sealed interface ConnectStep {
    /** Google must show its consent screen first. */
    data class NeedsConsent(val intentSender: IntentSender) : ConnectStep
    /** Access granted and the channel was read. */
    data class Connected(val channel: YouTubeChannel) : ConnectStep
    /** Access granted; this Google account simply has no YouTube channel. Still connected. */
    data object ConnectedNoChannel : ConnectStep
    /** Access granted, but the optional channel lookup failed. Still connected; [problem] says why. */
    data class ConnectedUnverified(val problem: YouTubeProblem) : ConnectStep
    /** Google rejected the token: access expired or the user revoked it. The connection was cleared. */
    data object AccessRevoked : ConnectStep
    /** The token lacks the YouTube permission. The connection was cleared. */
    data object PermissionMissing : ConnectStep
    /** The user closed or declined Google's consent screen. */
    data object Denied : ConnectStep
    data object NoInternet : ConnectStep
    /** Google's authorization step itself failed; nothing was granted. */
    data object AuthorizationFailed : ConnectStep
}

/**
 * The YouTube connection flow, kept free of UI so it can be unit-tested.
 *
 * Rule: **authorization success is separate from the optional channel lookup.** Once Google grants access the
 * connection is saved as connected. Reading the channel afterwards can fail (API not enabled, quota, no
 * network...) without turning a successful authorization into "could not connect". Only a rejected token
 * (revoked, expired) or a missing permission means the connection is really gone.
 *
 * The access token is used for one request and never stored or logged.
 */
class YouTubeConnectionManager @Inject constructor(
    private val accounts: AccountRepository,
    private val youTube: YouTubeRepository,
) {
    /** Starts, or re-checks, the connection. Silent when the user already granted access. */
    suspend fun connect(): ConnectStep = handle(accounts.requestYouTubeAccess())

    /** Handles the result of Google's consent screen. [resultOk] is false if the user backed out. */
    suspend fun onConsentResult(resultOk: Boolean, data: Intent?): ConnectStep {
        if (!resultOk) return ConnectStep.Denied
        return when (val access = accounts.completeYouTubeAccess(data)) {
            // Asking for consent again right after consenting means the permission was not granted.
            is YouTubeAccess.NeedsConsent -> ConnectStep.Denied
            else -> handle(access)
        }
    }

    suspend fun disconnect() = accounts.disconnectYouTube()

    private suspend fun handle(access: YouTubeAccess): ConnectStep = when (access) {
        is YouTubeAccess.NeedsConsent -> ConnectStep.NeedsConsent(access.intentSender)
        YouTubeAccess.NoInternet -> ConnectStep.NoInternet
        YouTubeAccess.Failed -> ConnectStep.AuthorizationFailed
        is YouTubeAccess.Granted -> verify(access.token)
    }

    private suspend fun verify(token: String): ConnectStep {
        // Authorization succeeded: record it first, so nothing below can lose it.
        accounts.markYouTubeAuthorized()
        return when (val result = youTube.fetchMyChannel(token)) {
            is Outcome.Success -> {
                val channel = result.value
                if (channel == null) {
                    accounts.setYouTubeChannelUnavailable(null)
                    ConnectStep.ConnectedNoChannel
                } else {
                    accounts.saveYouTubeChannel(channel)
                    ConnectStep.Connected(channel)
                }
            }
            is Outcome.Failure -> when (val error = result.error) {
                AppError.Unauthorized -> {
                    accounts.disconnectYouTube()
                    ConnectStep.AccessRevoked
                }
                AppError.PermissionDenied -> {
                    accounts.disconnectYouTube()
                    ConnectStep.PermissionMissing
                }
                else -> {
                    val problem = error.toProblem()
                    accounts.setYouTubeChannelUnavailable(problem)
                    ConnectStep.ConnectedUnverified(problem)
                }
            }
        }
    }
}

internal fun AppError.toProblem(): YouTubeProblem = when (this) {
    AppError.NoInternet -> YouTubeProblem.NoInternet
    is AppError.ApiNotEnabled -> YouTubeProblem.ApiNotEnabled
    is AppError.InvalidApiKey, is AppError.KeyRestricted, is AppError.MissingApiKey -> YouTubeProblem.KeyProblem
    AppError.QuotaExceeded -> YouTubeProblem.QuotaExceeded
    else -> YouTubeProblem.Other
}
