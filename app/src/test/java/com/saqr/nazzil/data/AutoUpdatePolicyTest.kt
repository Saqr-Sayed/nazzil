package com.saqr.nazzil.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoUpdatePolicyTest {
    @Test
    fun firstRunWhenEnabledAndIdle() {
        assertTrue(AutoUpdatePolicy.shouldRun(enabled = true, busy = false, now = 10_000_000L, lastAttemptMs = 0L))
    }

    @Test
    fun skipsWithinInterval() {
        val now = 100_000_000_000L
        assertFalse(AutoUpdatePolicy.shouldRun(true, false, now, now - AutoUpdatePolicy.INTERVAL_MS + 1))
    }

    @Test
    fun runsAfterInterval() {
        val now = 100_000_000_000L
        assertTrue(AutoUpdatePolicy.shouldRun(true, false, now, now - AutoUpdatePolicy.INTERVAL_MS))
    }

    @Test
    fun skipsWhenDisabledOrBusy() {
        assertFalse(AutoUpdatePolicy.shouldRun(enabled = false, busy = false, now = 5_000_000_000L, lastAttemptMs = 0L))
        assertFalse(AutoUpdatePolicy.shouldRun(enabled = true, busy = true, now = 5_000_000_000L, lastAttemptMs = 0L))
    }
}
