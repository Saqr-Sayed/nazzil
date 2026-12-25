package com.saqr.nazzil

import com.saqr.nazzil.engine.ErrorClassifier
import com.saqr.nazzil.engine.ErrorCode
import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorClassifierTest {
    @Test
    fun classifiesKnownFailures() {
        val cases = listOf(
            "ERROR: Unsupported URL: https://example.com/page" to ErrorCode.UNSUPPORTED_URL,
            "ERROR: [youtube] abc: Video unavailable" to ErrorCode.VIDEO_UNAVAILABLE,
            "ERROR: [youtube] abc: Private video. Sign in if you've been granted access to this video" to ErrorCode.PRIVATE_VIDEO,
            "ERROR: [youtube] abc: Sign in to confirm you're not a bot. Use --cookies-from-browser or --cookies" to ErrorCode.LOGIN_REQUIRED,
            "ERROR: [youtube] abc: This video is not available in your country" to ErrorCode.GEO_BLOCKED,
            "ERROR: [youtube] abc: Requested format is not available. Use --list-formats for a list of available formats" to ErrorCode.FORMAT_UNAVAILABLE,
            "ERROR: No space left on device" to ErrorCode.STORAGE_FULL,
            "OSError: [Errno 28] No space left on device" to ErrorCode.STORAGE_FULL,
            "ERROR: unable to open for writing: [Errno 13] Permission denied: '/storage/emulated/0/Download/x.mp4'" to ErrorCode.STORAGE_PERMISSION,
            "ERROR: Read timed out" to ErrorCode.TIMEOUT,
            "ERROR: unable to download webpage: <urlopen error [Errno -3] Temporary failure in name resolution>" to ErrorCode.NETWORK,
            "ERROR: [youtube] abc: Unable to download API page: HTTPSConnectionPool(host='www.youtube.com', port=443): Read timed out. (read timeout=20)" to ErrorCode.TIMEOUT,
            "ERROR: unable to download video data: HTTP Error 403: Forbidden" to ErrorCode.NETWORK,
            "ERROR: Postprocessing: ffmpeg not found. Please install or provide the path using --ffmpeg-location" to ErrorCode.FFMPEG_ERROR,
            "ERROR: Something unexpected happened" to ErrorCode.PROCESS_FAILED,
        )
        for ((detail, expected) in cases) {
            assertEquals("detail: $detail", expected, ErrorClassifier.classify(detail))
        }
    }

    @Test
    fun classifiesCancellation() {
        assertEquals(ErrorCode.CANCELLED, ErrorClassifier.classify("Cancelled"))
        assertEquals(ErrorCode.CANCELLED, ErrorClassifier.classify("download canceled by user"))
    }

    @Test
    fun handlesEmptyAndUnknownText() {
        assertEquals(ErrorCode.UNKNOWN, ErrorClassifier.classify(""))
        assertEquals(ErrorCode.UNKNOWN, ErrorClassifier.classify("   "))
    }

    @Test
    fun classificationIsCaseInsensitive() {
        assertEquals(ErrorCode.UNSUPPORTED_URL, ErrorClassifier.classify("unsupported url"))
        assertEquals(ErrorCode.STORAGE_FULL, ErrorClassifier.classify("no space left on device"))
    }
}
