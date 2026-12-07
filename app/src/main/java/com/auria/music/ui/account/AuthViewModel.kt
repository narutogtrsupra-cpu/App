package com.auria.music.ui.account

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import com.auria.music.domain.model.SignInDiagnostics
import com.auria.music.domain.model.SignInResult
import com.auria.music.domain.model.UserProfile
import com.auria.music.domain.model.YouTubeAccess
import com.auria.music.domain.model.YouTubeChannel
import com.auria.music.domain.repository.AccountRepository
import com.auria.music.domain.repository.YouTubeRepository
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
    val youTubeChannel: YouTubeChannel? = null,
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
    YouTubeDisconnected,
    NoInternet,
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val accounts: AccountRepository,
    private val youTube: YouTubeRepository,
) : ViewModel() {

    private val busy = MutableStateFlow(false)

    val uiState: StateFlow<AuthUiState> = combine(
        accounts.profile,
        accounts.youTubeChannel,
        busy,
    ) { profile, channel, isBusy ->
        AuthUiState(
            googleConfigured = accounts.isGoogleConfigured,
            profile = profile,
            youTubeChannel = channel,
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

    fun connectYouTube() {
        viewModelScope.launch {
            busy.value = true
            try {
                handle(accounts.requestYouTubeAccess())
            } finally {
                busy.value = false
            }
        }
    }

    /** Called with the result of Google's consent screen. */
    fun onConsentResult(resultCode: Int, data: Intent?) {
        viewModelScope.launch {
            if (resultCode != Activity.RESULT_OK) {
                _messages.tryEmit(AuthMessage.YouTubeDenied)
                return@launch
            }
            busy.value = true
            try {
                handle(accounts.completeYouTubeAccess(data))
            } finally {
                busy.value = false
            }
        }
    }

    fun disconnectYouTube() {
        viewModelScope.launch {
            accounts.disconnectYouTube()
            _messages.tryEmit(AuthMessage.YouTubeDisconnected)
        }
    }

    private suspend fun handle(access: YouTubeAccess) {
        when (access) {
            is YouTubeAccess.Granted -> loadChannel(access.token)
            is YouTubeAccess.NeedsConsent -> _consentRequests.tryEmit(access.intentSender)
            YouTubeAccess.Failed -> _messages.tryEmit(AuthMessage.YouTubeFailed)
        }
    }

    private suspend fun loadChannel(token: String) {
        when (val result = youTube.fetchMyChannel(token)) {
            is Outcome.Success -> {
                val channel = result.value
                if (channel == null) {
                    _messages.tryEmit(AuthMessage.YouTubeNoChannel)
                } else {
                    accounts.saveYouTubeChannel(channel)
                    _messages.tryEmit(AuthMessage.YouTubeConnected)
                }
            }
            is Outcome.Failure -> _messages.tryEmit(
                if (result.error == AppError.NoInternet) AuthMessage.NoInternet else AuthMessage.YouTubeFailed,
            )
        }
    }
}
