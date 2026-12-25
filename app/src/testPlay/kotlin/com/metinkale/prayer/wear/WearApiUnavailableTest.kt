package com.metinkale.prayer.wear

import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import java.util.concurrent.ExecutionException
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WearApiUnavailableTest {
    @Test
    fun `detects Wearable API unavailable through execution exception cause`() {
        val apiException = ApiException(
            Status(
                CommonStatusCodes.API_NOT_CONNECTED,
                "API: Wearable.API is not available on this device"
            )
        )
        assertTrue(ExecutionException(apiException).isWearApiUnavailable())
    }

    @Test
    fun `ignores other API errors`() {
        val apiException = ApiException(Status(CommonStatusCodes.NETWORK_ERROR, "network"))
        assertFalse(ExecutionException(apiException).isWearApiUnavailable())
        assertFalse(RuntimeException("other").isWearApiUnavailable())
    }
}
