package com.auria.music.di

import com.auria.music.BuildConfig
import android.content.Context
import com.auria.music.data.remote.jamendo.JamendoApi
import com.auria.music.data.remote.youtube.YouTubeApi
import com.auria.music.data.remote.youtube.signingCertSha1
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideJamendoApi(client: OkHttpClient, json: Json): JamendoApi =
        Retrofit.Builder()
            .baseUrl("https://api.jamendo.com/v3.0/")
            .client(client.newBuilder().addInterceptor(JamendoParamsInterceptor()).build())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(JamendoApi::class.java)

    @Provides
    @Singleton
    fun provideYouTubeApi(
        client: OkHttpClient,
        json: Json,
        @ApplicationContext context: Context,
    ): YouTubeApi {
        val interceptor = YouTubeParamsInterceptor(context.packageName, signingCertSha1(context))
        return Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/youtube/v3/")
            .client(client.newBuilder().addInterceptor(interceptor).build())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(YouTubeApi::class.java)
    }
}

/**
 * Adds the API key to every YouTube request. If the key is restricted to Android apps in Google
 * Cloud, Google also needs the package name and signing fingerprint, sent as headers.
 */
private class YouTubeParamsInterceptor(
    private val packageName: String,
    private val certSha1: String?,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
        // Requests made with the user's OAuth token (their own channel) are authorised by that token alone.
        // Adding the app's API key as well would only let a wrong, restricted or missing key break a call that
        // does not need it, so the key is added to anonymous requests (search) only.
        val usesOAuthToken = chain.request().header("Authorization") != null
        if (BuildConfig.YOUTUBE_API_KEY.isNotBlank() && !usesOAuthToken) {
            val url = chain.request().url.newBuilder()
                .addQueryParameter("key", BuildConfig.YOUTUBE_API_KEY)
                .build()
            builder.url(url)
            if (certSha1 != null) {
                builder.header("X-Android-Package", packageName)
                builder.header("X-Android-Cert", certSha1)
            }
        }
        return chain.proceed(builder.build())
    }
}

/** Adds the API key and JSON format to every Jamendo request. */
private class JamendoParamsInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val url = chain.request().url.newBuilder()
            .addQueryParameter("client_id", BuildConfig.JAMENDO_CLIENT_ID)
            .addQueryParameter("format", "json")
            .build()
        return chain.proceed(chain.request().newBuilder().url(url).build())
    }
}
