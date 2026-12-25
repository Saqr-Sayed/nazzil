package com.saqr.nazzil.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test fun `duration formats minutes and seconds`() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:07", formatDuration(7))
        assertEquals("1:05", formatDuration(65))
        assertEquals("59:59", formatDuration(3599))
    }

    @Test fun `duration formats hours with padded parts`() {
        assertEquals("1:00:00", formatDuration(3600))
        assertEquals("1:02:03", formatDuration(3723))
        assertEquals("10:00:00", formatDuration(36000))
    }

    @Test fun `duration handles null and negative values`() {
        assertEquals("0:00", formatDuration(null as Long?))
        assertEquals("0:00", formatDuration(-5))
        assertEquals("0:00", formatDuration(null as Double?))
        assertEquals("2:05", formatDuration(125.4))
    }

    @Test fun `eta delegates to duration and blanks null`() {
        assertEquals("", formatEta(null))
        assertEquals("", formatEta(-1))
        assertEquals("0:00", formatEta(0))
        assertEquals("1:01:01", formatEta(3661))
    }

    @Test fun `bytes pick readable binary units`() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("512 B", formatBytes(512))
        assertEquals("1.0 KB", formatBytes(1024))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("10.0 MB", formatBytes(10L * 1024 * 1024))
        assertEquals("2.5 GB", formatBytes((2.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test fun `bytes handles null and negative`() {
        assertEquals("", formatBytes(null))
        assertEquals("", formatBytes(-10))
    }

    @Test fun `speed appends per second suffix`() {
        assertEquals("", formatSpeed(null))
        assertEquals("", formatSpeed(0))
        assertEquals("1.5 MB/s", formatSpeed(1536L * 1024))
        assertEquals("20.0 KB/s", formatSpeed(20L * 1024))
    }

    @Test fun `views use compact latin units without trailing zero`() {
        assertEquals("", formatViews(null))
        assertEquals("0", formatViews(0))
        assertEquals("999", formatViews(999))
        assertEquals("1.5K", formatViews(1500))
        assertEquals("12K", formatViews(12000))
        assertEquals("1.3M", formatViews(1_250_000))
        assertEquals("2B", formatViews(2_000_000_000))
    }

    @Test fun `upload date becomes dashed iso date`() {
        assertEquals("2025-11-12", formatUploadDate("20251112"))
        assertEquals(null, formatUploadDate("2025-11-12"))
        assertEquals(null, formatUploadDate(""))
        assertEquals(null, formatUploadDate(null))
    }
}
