package com.auria.music.ui.account

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.model.SignInDiagnostics
import com.auria.music.domain.model.SignInResult
import com.auria.music.domain.model.UserProfile
import com.auria.music.domain.model.YouTubeConnection
import com.auria.music.domain.repository.AccountRepository
import com.auria.music.domain.youtube.ConnectStep
import com.auria.music.domain.youtube.YouTubeConnectionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val googleConfigured: Boolean,
    val profile: UserProfile? = null,
    /** Saved YouTube state (restored after restart). While [busy] a connect or re-check is running. */
    val youTube: YouTubeConnection = YouTubeConnection.Disconnected,
    /** True while a sign-in or YouTube request is in flight. */
    val busy: Boolean = false,
)

/** One-off notices shown as a snackbar (or text, during onboarding). */
enum class AuthMessage {
    SignInCancelled,
    NoGoogleAccount,
    SignInFailed,
    GoogleNotConfigured,
    GoogleSetupProblem,
    SignInCancelledQuickly,
    SignInInterrupted,
    GoogleUnavailable,
    SignedOut,
    YouTubeConnected,
    YouTubeDenied,
    YouTubeFailed,
    YouTubeNoChannel,
    YouTubeConnectedUnverified,
    YouTubeRevoked,
    YouTubePermissionMissing,
    YouTubeDisconnected,
    NoInternet,
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val accounts: AccountRepository,
    private val youTubeConnector: YouTubeConnectionManager,
) : ViewModel() {

    private val busy = MutableStateFlow(false)

    val uiState: StateFlow<AuthUiState> = combine(
        accounts.profile,
        accounts.youTubeConnection,
        busy,
    ) { profile, connection, isBusy ->
        AuthUiState(
            googleConfigured = accounts.isGoogleConfigured,
            profile = profile,
            youTube = connection,
            busy = isBusy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AuthUiState(googleConfigured = accounts.isGoogleConfigured),
    )

    private val _messages = MutableSharedFlow<AuthMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<AuthMessage> = _messages.asSharedFlow()

    /** Google's YouTube consent screen must be launched by the UI; this emits what to launch. */
    private val _consentRequests = MutableSharedFlow<IntentSender>(extraBufferCapacity = 1)
    val consentRequests: SharedFlow<IntentSender> = _consentRequests.asSharedFlow()

    /**
     * Signs in and reports the outcome. It is a suspend function run by the screen because
     * Google's account sheet needs the Activity, and onboarding waits for the result.
     */
    suspend fun signIn(activity: Activity): SignInResult {
        busy.value = true
        try {
            val result = accounts.signIn(activity)
            when (result) {
                is SignInResult.Success -> Unit
                SignInResult.Cancelled -> _messages.tryEmit(AuthMessage.SignInCancelled)
                SignInResult.NoAccount -> _messages.tryEmit(AuthMessage.NoGoogleAccount)
                SignInResult.NotConfigured -> _messages.tryEmit(AuthMessage.GoogleNotConfigured)
                SignInResult.SetupProblem -> _messages.tryEmit(AuthMessage.GoogleSetupProblem)
                SignInResult.CancelledQuickly -> _messages.tryEmit(AuthMessage.SignInCancelledQuickly)
                SignInResult.NoInternet -> _messages.tryEmit(AuthMessage.NoInternet)
                SignInResult.ProviderUnavailable -> _messages.tryEmit(AuthMessage.GoogleUnavailable)
                SignInResult.Interrupted -> _messages.tryEmit(AuthMessage.SignInInterrupted)
                SignInResult.Failed -> _messages.tryEmit(AuthMessage.SignInFailed)
            }
            return result
        } finally {
            busy.value = false
        }
    }

    /** What this build knows about its sign-in setup, for the diagnostics screen. */
    fun diagnostics(): SignInDiagnostics = accounts.diagnostics()

    fun signOut() {
        viewModelScope.launch {
            accounts.signOut()
            _messages.tryEmit(AuthMessage.SignedOut)
        }
    }

    /** Connects YouTube, or re-checks an existing connection (the Retry button). */
    fun connectYouTube() {
        viewModelScope.launch {
            busy.value = true
            try {
                report(youTubeConnector.connect())
            } finally {
                busy.value = false
            }
        }
    }

    /** Called with the result of Google's consent screen. */
    fun onConsentResult(resultCode: Int, data: Intent?) {
        viewModelScope.launch {
            busy.value = true
            try {
                report(youTubeConnector.onConsentResult(resultCode == Activity.RESULT_OK, data))
            } finally {
                busy.value = false
            }
        }
    }

    fun disconnectYouTube() {
        viewModelScope.launch {
            youTubeConnector.disconnect()
            _messages.tryEmit(AuthMessage.YouTubeDisconnected)
        }
    }

    private fun report(step: ConnectStep) {
        when (step) {
            is ConnectStep.NeedsConsent -> _consentRequests.tryEmit(step.intentSender)
            is ConnectStep.Connected -> _messages.tryEmit(AuthMessage.YouTubeConnected)
            ConnectStep.ConnectedNoChannel -> _messages.tryEmit(AuthMessage.YouTubeNoChannel)
            is ConnectStep.ConnectedUnverified -> _messages.tryEmit(AuthMessage.YouTubeConnectedUnverified)
            ConnectStep.AccessRevoked -> _messages.tryEmit(AuthMessage.YouTubeRevoked)
            ConnectStep.PermissionMissing -> _messages.tryEmit(AuthMessage.YouTubePermissionMissing)
            ConnectStep.Denied -> _messages.tryEmit(AuthMessage.YouTubeDenied)
            ConnectStep.NoInternet -> _messages.tryEmit(AuthMessage.NoInternet)
            ConnectStep.AuthorizationFailed -> _messages.tryEmit(AuthMessage.YouTubeFailed)
        }
    }
}
