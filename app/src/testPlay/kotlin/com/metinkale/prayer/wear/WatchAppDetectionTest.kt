package com.metinkale.prayer.wear

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WatchAppDetectionTest {
    @Test
    fun `detects watch app from advertised capability`() = runBlocking {
        var connectedCalls = 0
        val result = detectWatchApp(
            hasCapabilityNode = { true },
            hasConnectedNode = {
                connectedCalls++
                false
            },
            retryDelayMs = 0
        )

        assertTrue(result)
        assertTrue(connectedCalls == 0)
    }

    @Test
    fun `falls back to connected wear node without capability`() = runBlocking {
        val result = detectWatchApp(
            hasCapabilityNode = { false },
            hasConnectedNode = { true },
            retryDelayMs = 0
        )

        assertTrue(result)
    }

    @Test
    fun `retries transient detection failures`() = runBlocking {
        var attempts = 0
        val result = detectWatchApp(
            hasCapabilityNode = { ++attempts >= 3 },
            hasConnectedNode = { false },
            attempts = 3,
            retryDelayMs = 0
        )

        assertTrue(result)
        assertTrue(attempts == 3)
    }

    @Test
    fun `treats query exceptions as missing and keeps trying`() = runBlocking {
        var attempts = 0
        val result = detectWatchApp(
            hasCapabilityNode = {
                if (++attempts < 2) error("play services unavailable")
                true
            },
            hasConnectedNode = { false },
            attempts = 3,
            retryDelayMs = 0
        )

        assertTrue(result)
    }

    @Test
    fun `returns false when no watch is found after all attempts`() = runBlocking {
        var attempts = 0
        val result = detectWatchApp(
            hasCapabilityNode = {
                attempts++
                false
            },
            hasConnectedNode = { false },
            attempts = 3,
            retryDelayMs = 0
        )

        assertFalse(result)
        assertTrue(attempts == 3)
    }
}
