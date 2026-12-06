package com.auria.music.data.remote

import com.auria.music.domain.common.AppError
import com.auria.music.domain.common.Outcome
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class SafeApiCallTest {

    @Test fun successIsWrapped() = runTest {
        assertEquals(Outcome.Success(42), safeApiCall { 42 })
    }

    @Test fun ioErrorMeansNoInternet() = runTest {
        assertEquals(Outcome.Failure(AppError.NoInternet), safeApiCall<Int> { throw IOException("offline") })
    }

    @Test fun httpErrorKeepsTheStatusCode() = runTest {
        val response = Response.error<Any>(503, "".toResponseBody(null))
        val result = safeApiCall<Int> { throw HttpException(response) }
        assertEquals(Outcome.Failure(AppError.Api("HTTP 503")), result)
    }

    @Test fun badJsonIsAnApiError() = runTest {
        val result = safeApiCall<Int> { throw SerializationException("bad") }
        assertEquals(Outcome.Failure(AppError.Api("Unexpected response")), result)
    }

    @Test fun anythingElseIsUnknown() = runTest {
        val result = safeApiCall<Int> { throw IllegalStateException("boom") }
        assertEquals(Outcome.Failure(AppError.Unknown("boom")), result)
    }

    @Test fun cancellationIsNotSwallowed() = runTest {
        var rethrown = false
        try {
            safeApiCall<Int> { throw CancellationException("cancelled") }
        } catch (e: CancellationException) {
            rethrown = true
        }
        assertTrue(rethrown)
    }
}
