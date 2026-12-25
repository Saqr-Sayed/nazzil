package com.saqr.nazzil

import com.saqr.nazzil.engine.UrlInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlInputTest {
    @Test
    fun parsesPlainVideoUrl() {
        val r = UrlInput.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ").getOrThrow()
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", r.url)
        assertTrue(r.hasVideoParam)
        assertFalse(r.hasListParam)
    }

    @Test
    fun extractsUrlFromSharedTextAndTrimsPunctuation() {
        val r = UrlInput.parse("  شاهد هذا: https://vimeo.com/76979871.  ").getOrThrow()
        assertEquals("https://vimeo.com/76979871", r.url)
    }

    @Test
    fun trimsWrappingBracketsAndQuotes() {
        val r = UrlInput.parse("(https://example.com/video?id=1)").getOrThrow()
        assertEquals("https://example.com/video?id=1", r.url)
    }

    @Test
    fun detectsWatchAndListUrl() {
        val r = UrlInput.parse("https://www.youtube.com/watch?v=abc123&list=PL123&index=4").getOrThrow()
        assertTrue(r.hasVideoParam)
        assertTrue(r.hasListParam)
    }

    @Test
    fun detectsPurePlaylistUrl() {
        val r = UrlInput.parse("https://www.youtube.com/playlist?list=PL123").getOrThrow()
        assertFalse(r.hasVideoParam)
        assertTrue(r.hasListParam)
    }

    @Test
    fun rejectsBlankInput() {
        assertTrue(UrlInput.parse("   ").isFailure)
    }

    @Test
    fun rejectsNonHttpSchemes() {
        assertTrue(UrlInput.parse("ftp://example.com/file").isFailure)
        assertTrue(UrlInput.parse("javascript:alert(1)").isFailure)
        assertTrue(UrlInput.parse("file:///etc/passwd").isFailure)
    }

    @Test
    fun rejectsLeadingDashToPreventOptionInjection() {
        assertTrue(UrlInput.parse("-https://example.com/x").isFailure)
        assertTrue(UrlInput.parse("--exec https://example.com/x").isFailure)
    }

    @Test
    fun rejectsHostWithoutDot() {
        assertTrue(UrlInput.parse("https://notahost/path").isFailure)
    }

    @Test
    fun rejectsGarbageText() {
        assertTrue(UrlInput.parse("hello world").isFailure)
    }

    @Test
    fun keepsQueryParametersAndPorts() {
        val r = UrlInput.parse("https://media.example.org:8443/a/b.mp4?token=xyz#t=1").getOrThrow()
        assertEquals("https://media.example.org:8443/a/b.mp4?token=xyz#t=1", r.url)
    }
}
