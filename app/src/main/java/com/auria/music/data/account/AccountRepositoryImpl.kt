package com.auria.music.data.account

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.SystemClock
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.auria.music.BuildConfig
import com.auria.music.data.remote.youtube.signingCertSha1
import com.auria.music.domain.model.AccountMode
import com.auria.music.domain.model.SignInDiagnostics
import com.auria.music.domain.model.SignInResult
import com.auria.music.domain.model.UserProfile
import com.auria.music.domain.model.YouTubeAccess
import com.auria.music.domain.model.YouTubeChannel
import com.auria.music.domain.model.YouTubeConnection
import com.auria.music.domain.model.YouTubeProblem
import com.auria.music.domain.repository.AccountRepository
import com.auria.music.domain.repository.SettingsRepository
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Google sign-in through Credential Manager, and read-only YouTube access through Google's
 * Authorization API.
 *
 * Privacy and security notes:
 * - Only the profile (email, name, photo URL) and the YouTube channel title are saved on the device.
 * - The Google ID token is not kept. There is no Auria server, so nothing would verify it.
 * - The YouTube access token (valid about one hour) is never stored. It is requested when needed;
 *   Google returns it silently once the user has granted access, so no refresh token is kept either.
 */
// Keys of the saved YouTube connection. No tokens are ever stored, only these flags and the channel's public name.
internal val CHANNEL_TITLE = stringPreferencesKey("youtube_channel_title")
internal val CHANNEL_THUMB = stringPreferencesKey("youtube_channel_thumb")
internal val YT_AUTHORIZED = booleanPreferencesKey("youtube_authorized")
internal val YT_PROBLEM = stringPreferencesKey("youtube_problem")

/** Rebuilds the saved YouTube connection after an app restart. */
internal fun Preferences.toYouTubeConnection(): YouTubeConnection {
    val title = this[CHANNEL_TITLE]
    // A channel saved by an earlier version implies access was granted.
    if (this[YT_AUTHORIZED] != true && title == null) return YouTubeConnection.Disconnected
    return YouTubeConnection.Connected(
        channel = title?.let { YouTubeChannel(title = it, thumbnailUrl = this[CHANNEL_THUMB]) },
        problem = this[YT_PROBLEM]?.let { name -> YouTubeProblem.entries.firstOrNull { it.name == name } },
    )
}

@Singleton
class AccountRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
    private val settings: SettingsRepository,
) : AccountRepository {

    override val isGoogleConfigured: Boolean
        get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    private val prefsFlow: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override val profile: Flow<UserProfile?> = prefsFlow.map { prefs ->
        val email = prefs[EMAIL] ?: return@map null
        UserProfile(email = email, displayName = prefs[NAME] ?: email, photoUrl = prefs[PHOTO])
    }

    override val youTubeConnection: Flow<YouTubeConnection> = prefsFlow.map { it.toYouTubeConnection() }

    override fun diagnostics(): SignInDiagnostics = SignInDiagnostics(
        packageName = context.packageName,
        signingSha1 = signingCertSha1(context)?.let(::formatFingerprint),
        webClientIdSet = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank(),
        projectNumber = projectNumberOf(BuildConfig.GOOGLE_WEB_CLIENT_ID),
        isDebugBuild = BuildConfig.DEBUG,
        androidApi = Build.VERSION.SDK_INT,
    )

    override suspend fun signIn(activity: Activity): SignInResult {
        if (!isGoogleConfigured) return SignInResult.NotConfigured
        if (!isOnline()) return SignInResult.NoInternet
        val startedAt = SystemClock.elapsedRealtime()
        return try {
            val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setNonce(newNonce())
                .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                val profile = UserProfile(
                    email = google.id,
                    displayName = google.displayName?.takeIf { it.isNotBlank() } ?: google.id,
                    photoUrl = google.profilePictureUri?.toString(),
                )
                saveProfile(profile)
                SignInResult.Success(profile)
            } else {
                SignInResult.Failed
            }
        } catch (e: CancellationException) {
            throw e // never swallow coroutine cancellation
        } catch (e: Exception) {
            // Covers every Credential Manager exception, token parsing errors and rare runtime errors on unusual
            // devices: sign-in must never crash the app. Only the kind of failure is kept, never its details.
            classifySignInFailure(e, SystemClock.elapsedRealtime() - startedAt, isOnline())
        }
    }

    /** True when the device has an internet connection that Android has validated. */
    private fun isOnline(): Boolean = try {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = manager?.getNetworkCapabilities(manager.activeNetwork)
        capabilities != null &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (e: Exception) {
        true // if the check itself fails, let the real sign-in attempt decide
    }

    override suspend fun signOut() {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            // The local data is still cleared below, so the app really is signed out.
        }
        dataStore.edit { prefs ->
            listOf(EMAIL, NAME, PHOTO, CHANNEL_TITLE, CHANNEL_THUMB, YT_AUTHORIZED, YT_PROBLEM).forEach { prefs.remove(it) }
        }
        settings.setAccountMode(AccountMode.Guest)
    }

    override suspend fun requestYouTubeAccess(): YouTubeAccess = try {
        val builder = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(YOUTUBE_READONLY_SCOPE)))
        prefsFlow.first()[EMAIL]?.let { builder.setAccount(Account(it, GOOGLE_ACCOUNT_TYPE)) }
        Identity.getAuthorizationClient(context).authorize(builder.build()).await().toAccess()
    } catch (e: ApiException) {
        e.toYouTubeFailure()
    }

    override suspend fun completeYouTubeAccess(data: Intent?): YouTubeAccess = try {
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data).toAccess()
    } catch (e: ApiException) {
        e.toYouTubeFailure()
    }

    private fun ApiException.toYouTubeFailure(): YouTubeAccess =
        if (statusCode == CommonStatusCodes.NETWORK_ERROR) YouTubeAccess.NoInternet else YouTubeAccess.Failed

    override suspend fun markYouTubeAuthorized() {
        dataStore.edit { prefs -> prefs[YT_AUTHORIZED] = true }
    }

    override suspend fun setYouTubeChannelUnavailable(problem: YouTubeProblem?) {
        dataStore.edit { prefs ->
            prefs[YT_AUTHORIZED] = true
            prefs.remove(CHANNEL_TITLE)
            prefs.remove(CHANNEL_THUMB)
            if (problem != null) prefs[YT_PROBLEM] = problem.name else prefs.remove(YT_PROBLEM)
        }
    }

    override suspend fun saveYouTubeChannel(channel: YouTubeChannel) {
        dataStore.edit { prefs ->
            prefs[YT_AUTHORIZED] = true
            prefs.remove(YT_PROBLEM)
            prefs[CHANNEL_TITLE] = channel.title
            val thumb = channel.thumbnailUrl
            if (thumb != null) prefs[CHANNEL_THUMB] = thumb else prefs.remove(CHANNEL_THUMB)
        }
    }

    override suspend fun disconnectYouTube() {
        dataStore.edit { prefs ->
            prefs.remove(CHANNEL_TITLE)
            prefs.remove(CHANNEL_THUMB)
            prefs.remove(YT_AUTHORIZED)
            prefs.remove(YT_PROBLEM)
        }
    }

    private suspend fun saveProfile(profile: UserProfile) {
        dataStore.edit { prefs ->
            // A different account must not inherit the previous account's YouTube channel.
            if (prefs[EMAIL] != profile.email) {
                prefs.remove(CHANNEL_TITLE)
                prefs.remove(CHANNEL_THUMB)
                prefs.remove(YT_AUTHORIZED)
                prefs.remove(YT_PROBLEM)
            }
            prefs[EMAIL] = profile.email
            prefs[NAME] = profile.displayName
            val photo = profile.photoUrl
            if (photo != null) prefs[PHOTO] = photo else prefs.remove(PHOTO)
        }
        settings.setAccountMode(AccountMode.Google)
    }

    private fun AuthorizationResult.toAccess(): YouTubeAccess {
        if (hasResolution()) {
            val sender = pendingIntent?.intentSender
            return if (sender != null) YouTubeAccess.NeedsConsent(sender) else YouTubeAccess.Failed
        }
        val token = accessToken
        return if (token.isNullOrBlank()) YouTubeAccess.Failed else YouTubeAccess.Granted(token)
    }

    private fun newNonce(): String {
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
        val EMAIL = stringPreferencesKey("google_email")
        val NAME = stringPreferencesKey("google_name")
        val PHOTO = stringPreferencesKey("google_photo")
    }
}
