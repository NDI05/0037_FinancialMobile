package com.pam.recap.data.backend

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackendErrorsCategoryTest {
    @Test
    fun `category unavailable is configuration not a network outage`() {
        val error = backendError(503, BackendErrorCodes.CATEGORY_UNAVAILABLE)

        assertTrue("expected Validation, got $error", error is AppError.Validation)
        assertEquals(AppErrorRules.CATEGORY_DISABLED, (error as AppError.Validation).rule)
    }

    @Test
    fun `a budget body error field is the machine code`() {
        // The drain budget response is `{error, jobs}` rather than the usual `{code, message}`.
        // Reading only `code` used to downgrade it to a generic rate limit.
        val parsed = com.pam.recap.core.util.PamJson.decodeFromString(
            BackendErrorBody.serializer(),
            """{"error":"budget_exhausted","jobs":[{"id":"cj_1","state":"PENDING"}]}""",
        )

        assertEquals("budget_exhausted", parsed.machineCode)
        assertEquals(
            AppError.RateLimited("budget_exhausted"),
            backendError(429, parsed.machineCode),
        )
    }

    @Test
    fun `other 503 responses keep the generic network mapping`() {
        val error = backendError(503, null)

        assertTrue("expected Network, got $error", error is AppError.Network)
        assertEquals("backend_503", (error as AppError.Network).debugDetail)
    }
}
