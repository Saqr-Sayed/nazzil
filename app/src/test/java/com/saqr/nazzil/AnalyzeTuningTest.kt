package com.saqr.nazzil

import com.saqr.nazzil.engine.AnalysisException
import com.saqr.nazzil.engine.AnalyzeTuning
import com.saqr.nazzil.engine.ErrorCode
import com.saqr.nazzil.engine.FormatInfo
import com.saqr.nazzil.engine.MediaInfo
import com.saqr.nazzil.engine.PlaylistEntry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzeTuningTest {
    @Test
    fun retriesOnRecoverableFailureOnly() {
        assertTrue(AnalyzeTuning.shouldRetryDefault(null, AnalysisException(ErrorCode.NETWORK, "x")))
        assertTrue(AnalyzeTuning.shouldRetryDefault(null, AnalysisException(ErrorCode.PROCESS_FAILED, null)))
        assertTrue(AnalyzeTuning.shouldRetryDefault(null, AnalysisException(ErrorCode.LOGIN_REQUIRED, null)))
        assertTrue(AnalyzeTuning.shouldRetryDefault(null, null))
        assertFalse(AnalyzeTuning.shouldRetryDefault(null, AnalysisException(ErrorCode.CANCELLED, null)))
        assertFalse(AnalyzeTuning.shouldRetryDefault(null, AnalysisException(ErrorCode.TIMEOUT, null)))
        assertFalse(AnalyzeTuning.shouldRetryDefault(null, AnalysisException(ErrorCode.ENGINE_INIT, null)))
    }

    @Test
    fun retriesOnlyWhenFastClientReturnsNoContent() {
        assertTrue(AnalyzeTuning.shouldRetryDefault(MediaInfo(type = "video"), null))
        assertFalse(
            AnalyzeTuning.shouldRetryDefault(
                MediaInfo(type = "video", formats = listOf(FormatInfo(format_id = "18"))),
                null,
            ),
        )
        assertFalse(
            AnalyzeTuning.shouldRetryDefault(
                MediaInfo(type = "playlist", entries = listOf(PlaylistEntry(id = "a"))),
                null,
            ),
        )
    }
}
