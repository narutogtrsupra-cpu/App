package com.auria.music.domain.youtube

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.auria.music.data.account.CHANNEL_TITLE
import com.auria.music.data.account.FakeAccountRepository
import com.auria.music.data.account.YT_AUTHORIZED
import com.auria.music.data.account.toYouTubeConnection
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.YouTubeAccess
import com.auria.music.domain.model.YouTubeChannel
import com.auria.music.domain.model.YouTubeConnection
import com.auria.music.domain.model.YouTubeProblem
import com.auria.music.domain.model.YouTubeVideo
import com.auria.music.domain.repository.YouTubeRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class FakeYouTube(var channel: Outcome<YouTubeChannel?>) : YouTubeRepository {
    var tokensSeen = 0
    override suspend fun searchVideos(query: String): Outcome<List<YouTubeVideo>> = Outcome.Success(emptyList())
    override suspend fun fetchMyChannel(accessToken: String): Outcome<YouTubeChannel?> {
        tokensSeen++
        return channel
    }
}

class YouTubeConnectionManagerTest {
    private val channel = YouTubeChannel("My Channel", "https://img/x.jpg")

    private fun setup(result: Outcome<YouTubeChannel?>) =
        FakeAccountRepository().also { it.nextAccess = YouTubeAccess.Granted("token") } to FakeYouTube(result)

    @Test fun authorizationThenChannelReadIsConnectedAndSurvivesRestart() = runTest {
        val (accounts, api) = setup(Outcome.Success(channel))
        val step = YouTubeConnectionManager(accounts, api).connect()
        assertEquals(ConnectStep.Connected(channel), step)

        // "Restart": a brand new manager and a state rebuilt from the saved preferences.
        assertEquals(YouTubeConnection.Connected(channel, problem = null), accounts.restored())
    }

    @Test fun failedChannelLookupAfterSuccessfulAuthorizationStaysConnected() = runTest {
        val (accounts, api) = setup(Outcome.Failure(AppError.ApiNotEnabled("YouTube Data API v3")))
        val step = YouTubeConnectionManager(accounts, api).connect()
        assertEquals(ConnectStep.ConnectedUnverified(YouTubeProblem.ApiNotEnabled), step)
        // Not "could not connect": access is saved, with the reason kept for display and retry.
        assertEquals(YouTubeConnection.Connected(null, YouTubeProblem.ApiNotEnabled), accounts.restored())
    }

    @Test fun networkFailureAfterAuthorizationIsRecordedAsNoInternetProblem() = runTest {
        val (accounts, api) = setup(Outcome.Failure(AppError.NoInternet))
        val step = YouTubeConnectionManager(accounts, api).connect()
        assertEquals(ConnectStep.ConnectedUnverified(YouTubeProblem.NoInternet), step)
        assertTrue(accounts.restored() is YouTubeConnection.Connected)
    }

    @Test fun quotaKeyAndOtherApiErrorsMapToProblems() = runTest {
        val cases = mapOf<AppError, YouTubeProblem>(
            AppError.QuotaExceeded to YouTubeProblem.QuotaExceeded,
            AppError.InvalidApiKey("K") to YouTubeProblem.KeyProblem,
            AppError.KeyRestricted("K") to YouTubeProblem.KeyProblem,
            AppError.Api("HTTP 500") to YouTubeProblem.Other,
        )
        for ((error, problem) in cases) {
            val (accounts, api) = setup(Outcome.Failure(error))
            assertEquals(ConnectStep.ConnectedUnverified(problem), YouTubeConnectionManager(accounts, api).connect())
        }
    }

    @Test fun retryAfterAFailureClearsTheProblem() = runTest {
        val (accounts, api) = setup(Outcome.Failure(AppError.NoInternet))
        val manager = YouTubeConnectionManager(accounts, api)
        manager.connect()
        api.channel = Outcome.Success(channel)
        assertEquals(ConnectStep.Connected(channel), manager.connect())
        assertEquals(YouTubeConnection.Connected(channel, null), accounts.restored())
    }

    @Test fun accountWithoutChannelIsStillConnected() = runTest {
        val (accounts, api) = setup(Outcome.Success(null))
        assertEquals(ConnectStep.ConnectedNoChannel, YouTubeConnectionManager(accounts, api).connect())
        assertEquals(YouTubeConnection.Connected(null, null), accounts.restored())
    }

    @Test fun revokedOrExpiredAccessClearsTheConnection() = runTest {
        val (accounts, api) = setup(Outcome.Success(channel))
        val manager = YouTubeConnectionManager(accounts, api)
        manager.connect()
        assertTrue(accounts.restored() is YouTubeConnection.Connected)

        api.channel = Outcome.Failure(AppError.Unauthorized)
        assertEquals(ConnectStep.AccessRevoked, manager.connect())
        assertEquals(YouTubeConnection.Disconnected, accounts.restored())
    }

    @Test fun missingPermissionClearsTheConnection() = runTest {
        val (accounts, api) = setup(Outcome.Failure(AppError.PermissionDenied))
        assertEquals(ConnectStep.PermissionMissing, YouTubeConnectionManager(accounts, api).connect())
        assertEquals(YouTubeConnection.Disconnected, accounts.restored())
    }

    @Test fun consentDeclinedOrReaskedIsDeniedAndNothingIsSaved() = runTest {
        val (accounts, api) = setup(Outcome.Success(channel))
        val manager = YouTubeConnectionManager(accounts, api)
        assertEquals(ConnectStep.Denied, manager.onConsentResult(resultOk = false, data = null))
        assertEquals(YouTubeConnection.Disconnected, accounts.restored())
        assertEquals(0, api.tokensSeen)
    }

    @Test fun consentGrantedThenVerified() = runTest {
        val (accounts, api) = setup(Outcome.Success(channel))
        accounts.consentResult = YouTubeAccess.Granted("t2")
        val step = YouTubeConnectionManager(accounts, api).onConsentResult(resultOk = true, data = null)
        assertEquals(ConnectStep.Connected(channel), step)
    }

    @Test fun authorizationFailureAndOfflineAreReportedWithoutSavingAnything() = runTest {
        val accounts = FakeAccountRepository()
        val api = FakeYouTube(Outcome.Success(channel))
        val manager = YouTubeConnectionManager(accounts, api)
        accounts.nextAccess = YouTubeAccess.Failed
        assertEquals(ConnectStep.AuthorizationFailed, manager.connect())
        accounts.nextAccess = YouTubeAccess.NoInternet
        assertEquals(ConnectStep.NoInternet, manager.connect())
        assertEquals(YouTubeConnection.Disconnected, accounts.restored())
        assertEquals(0, api.tokensSeen)
    }

    @Test fun disconnectForgetsEverything() = runTest {
        val (accounts, api) = setup(Outcome.Success(channel))
        val manager = YouTubeConnectionManager(accounts, api)
        manager.connect()
        manager.disconnect()
        assertEquals(YouTubeConnection.Disconnected, accounts.restored())
    }

    @Test fun savedPreferencesFromAnOlderVersionStillRestoreAsConnected() {
        val prefs = mutablePreferencesOf(CHANNEL_TITLE to "Old channel")
        val restored = prefs.toYouTubeConnection() as YouTubeConnection.Connected
        assertEquals(YouTubeChannel("Old channel", null), restored.channel)
        assertNull(restored.problem)
    }

    @Test fun emptyPreferencesRestoreAsDisconnected() {
        assertEquals(YouTubeConnection.Disconnected, mutablePreferencesOf().toYouTubeConnection())
        assertFalse(mutablePreferencesOf(YT_AUTHORIZED to false).toYouTubeConnection() is YouTubeConnection.Connected)
    }
}
