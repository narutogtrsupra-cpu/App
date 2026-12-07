package com.auria.music.data.account

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.auria.music.domain.model.SignInResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SignInFailuresTest {

    private val slow = QUICK_CANCEL_MS + 5_000

    @Test fun slowCancelIsARealCancel() {
        assertEquals(
            SignInResult.Cancelled,
            classifySignInFailure(GetCredentialCancellationException("cancelled"), slow, online = true),
        )
    }

    @Test fun instantCancelIsFlaggedAsLikelySetupProblem() {
        assertEquals(
            SignInResult.CancelledQuickly,
            classifySignInFailure(GetCredentialCancellationException("cancelled"), 300, online = true),
        )
    }

    @Test fun developerConsoleMessageIsASetupProblem() {
        val error = NoCredentialException("[28444] Developer console is not set up correctly.")
        assertEquals(SignInResult.SetupProblem, classifySignInFailure(error, slow, online = true))
        // A setup problem is reported as such even if connectivity also looks bad.
        assertEquals(SignInResult.SetupProblem, classifySignInFailure(error, slow, online = false))
    }

    @Test fun noCredentialWithoutSetupHintIsNoAccountWhenOnline() {
        assertEquals(
            SignInResult.NoAccount,
            classifySignInFailure(NoCredentialException("no credentials available"), slow, online = true),
        )
    }

    @Test fun noCredentialOfflineIsNoInternet() {
        assertEquals(
            SignInResult.NoInternet,
            classifySignInFailure(NoCredentialException("no credentials available"), slow, online = false),
        )
    }

    @Test fun missingOrUnsupportedProviderIsProviderUnavailable() {
        assertEquals(
            SignInResult.ProviderUnavailable,
            classifySignInFailure(GetCredentialProviderConfigurationException("x"), slow, online = true),
        )
        assertEquals(
            SignInResult.ProviderUnavailable,
            classifySignInFailure(GetCredentialUnsupportedException("x"), slow, online = true),
        )
    }

    @Test fun interruptionIsRetryableUnlessOffline() {
        assertEquals(
            SignInResult.Interrupted,
            classifySignInFailure(GetCredentialInterruptedException("x"), slow, online = true),
        )
        assertEquals(
            SignInResult.NoInternet,
            classifySignInFailure(GetCredentialInterruptedException("x"), slow, online = false),
        )
    }

    @Test fun unknownCredentialErrorsFallBackToFailed() {
        assertEquals(
            SignInResult.Failed,
            classifySignInFailure(GetCredentialUnknownException("x"), slow, online = true),
        )
        assertEquals(
            SignInResult.NoInternet,
            classifySignInFailure(GetCredentialUnknownException("x"), slow, online = false),
        )
        assertEquals(
            SignInResult.SetupProblem,
            classifySignInFailure(GetCredentialUnknownException("28444"), slow, online = true),
        )
    }

    @Test fun nonCredentialExceptionsAreFailed() {
        assertEquals(SignInResult.Failed, classifySignInFailure(IllegalStateException("x"), slow, online = true))
    }

    @Test fun fingerprintIsFormattedForGoogleCloudConsole() {
        assertEquals("04:31:4C:38", formatFingerprint("04314c38"))
        assertEquals("", formatFingerprint(""))
    }

    @Test fun projectNumberIsTheDigitsBeforeTheFirstDash() {
        assertEquals("1234567890", projectNumberOf("1234567890-abcdef.apps.googleusercontent.com"))
        assertNull(projectNumberOf("abc-def.apps.googleusercontent.com"))
        assertNull(projectNumberOf("nodash"))
        assertNull(projectNumberOf(""))
    }
}
