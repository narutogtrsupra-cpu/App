package com.auria.music.data.remote.jamendo

import com.auria.music.domain.common.AppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JamendoErrorsTest {

    @Test fun codeZeroIsSuccess() {
        assertNull(JamendoHeaders(status = "success", code = 0).toAppError())
    }

    @Test fun rejectedClientIdIsReportedAsInvalidKey() {
        // This is what Jamendo returns for a wrong client_id (code 5, "Invalid Client Id Error").
        val headers = JamendoHeaders(
            status = "failed",
            code = 5,
            errorMessage = "Jamendo Api Invalid Client Id Error: Your credential is not authorized.",
        )
        assertEquals(AppError.InvalidApiKey("JAMENDO_CLIENT_ID"), headers.toAppError())
    }

    @Test fun otherCodesKeepTheirMessage() {
        assertEquals(AppError.Api("Something broke"), JamendoHeaders(code = 7, errorMessage = "Something broke").toAppError())
        assertEquals(AppError.Api("Jamendo error 9"), JamendoHeaders(code = 9).toAppError())
    }
}
