package com.auria.music.data.remote

import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/** Runs a network call and converts every ordinary failure into an [Outcome.Failure]. */
internal suspend fun <T> safeApiCall(block: suspend () -> T): Outcome<T> =
    try {
        Outcome.Success(block())
    } catch (e: CancellationException) {
        throw e // never swallow coroutine cancellation
    } catch (e: IOException) {
        Outcome.Failure(AppError.NoInternet)
    } catch (e: HttpException) {
        Outcome.Failure(AppError.Api("HTTP ${e.code()}"))
    } catch (e: SerializationException) {
        Outcome.Failure(AppError.Api("Unexpected response"))
    } catch (e: Exception) {
        Outcome.Failure(AppError.Unknown(e.message))
    }
