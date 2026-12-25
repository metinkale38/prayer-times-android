package com.metinkale.prayer

import dev.metinkale.openprayertimes.HttpStatusException
import dev.metinkale.openprayertimes.TooManyRequestsException
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrashReporterFilterTest {
    @Test
    fun `suppresses client-side HTTP rejections including rate limits`() {
        assertFalse(CrashReporter.shouldReport(TooManyRequestsException(retryAfterSeconds = 30)))
        assertFalse(CrashReporter.shouldReport(HttpStatusException(404, "Not Found")))
        assertFalse(CrashReporter.shouldReport(HttpStatusException(400, "Bad Request")))
    }

    @Test
    fun `keeps server errors reportable`() {
        assertTrue(CrashReporter.shouldReport(HttpStatusException(500, "Internal Server Error")))
    }
}
