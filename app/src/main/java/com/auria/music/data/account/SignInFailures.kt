package com.auria.music.data.account

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.auria.music.domain.model.SignInResult

/**
 * A cancellation that arrives sooner than this after the request cannot be a person choosing an account and
 * dismissing the sheet: the sheet takes about a second just to appear. Android's Credential Manager is known to
 * report some Google Cloud setup problems (no Android OAuth client for this package and signing SHA-1, the
 * account not being a test user) as a plain "cancelled", so a very quick one is reported separately.
 * This is a heuristic, not proof, and the wording shown to the user says so.
 */
internal const val QUICK_CANCEL_MS = 1_500L

/**
 * Sorts a failed Credential Manager call into the cases the user needs to tell apart:
 * a real cancel, no internet, no Google account, an OAuth setup problem, an unavailable credential provider,
 * an interruption, or an unknown failure. Pure function, so it can be unit-tested without a device.
 *
 * @param elapsedMs time between starting the request and the failure.
 * @param online whether the device had a validated internet connection.
 */
internal fun classifySignInFailure(error: Exception, elapsedMs: Long, online: Boolean): SignInResult = when (error) {
    is GetCredentialCancellationException ->
        if (elapsedMs < QUICK_CANCEL_MS) SignInResult.CancelledQuickly else SignInResult.Cancelled
    is NoCredentialException -> when {
        looksLikeSetupProblem(error.message) -> SignInResult.SetupProblem
        !online -> SignInResult.NoInternet
        else -> SignInResult.NoAccount
    }
    is GetCredentialInterruptedException -> if (online) SignInResult.Interrupted else SignInResult.NoInternet
    is GetCredentialProviderConfigurationException,
    is GetCredentialUnsupportedException -> SignInResult.ProviderUnavailable
    is GetCredentialException -> when {
        looksLikeSetupProblem(error.message) -> SignInResult.SetupProblem
        !online -> SignInResult.NoInternet
        else -> SignInResult.Failed
    }
    else -> SignInResult.Failed
}

/** Google reports a misconfigured OAuth client as "[28444] Developer console is not set up correctly." */
internal fun looksLikeSetupProblem(message: String?): Boolean {
    val text = message.orEmpty()
    return text.contains("28444") || text.contains("Developer console is not set up", ignoreCase = true)
}

/** "04314C38..." (40 hex characters) to "04:31:4C:38:...", the form Google Cloud Console asks for. */
internal fun formatFingerprint(hex: String): String =
    hex.uppercase().chunked(2).joinToString(":")

/**
 * The Google Cloud project number is the digits before the first "-" of an OAuth client ID. It identifies the
 * project and is not secret, but it lets the user check that the Web and Android clients are in the same project.
 */
internal fun projectNumberOf(clientId: String): String? =
    clientId.substringBefore('-', missingDelimiterValue = "").takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
