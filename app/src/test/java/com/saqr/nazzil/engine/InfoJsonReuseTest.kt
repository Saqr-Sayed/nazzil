package com.saqr.nazzil.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InfoJsonReuseTest {
    private val video = MediaInfo(type = "video", id = "v1", title = "Video")

    @Test
    fun allowsRegularSingleVideos() {
        assertTrue(InfoJsonReuse.canReuse(video, DownloadOptions()))
        assertTrue(InfoJsonReuse.canReuse(video, DownloadOptions(playlistMode = PlaylistMode.CURRENT)))
        assertTrue(InfoJsonReuse.canReuse(video.copy(live_status = "was_live"), DownloadOptions()))
    }

    @Test
    fun rejectsLiveAndUpcoming() {
        assertFalse(InfoJsonReuse.canReuse(video.copy(is_live = true), DownloadOptions()))
        for (status in listOf("is_live", "is_upcoming", "post_live")) {
            assertFalse(status, InfoJsonReuse.canReuse(video.copy(live_status = status), DownloadOptions()))
        }
    }

    @Test
    fun rejectsSubtitleRequestsBecauseAnalysisDoesNotFetchThem() {
        val rejected = listOf(
            DownloadOptions(writeSubs = true),
            DownloadOptions(writeAutoSubs = true),
            DownloadOptions(embedSubs = true),
            DownloadOptions(convertSubs = SubConvert.SRT),
        )
        rejected.forEach { assertFalse(it.toString(), InfoJsonReuse.canReuse(video, it)) }
    }

    @Test
    fun rejectsFullAndSelectedPlaylists() {
        assertFalse(InfoJsonReuse.canReuse(video, DownloadOptions(playlistMode = PlaylistMode.ALL)))
        assertFalse(InfoJsonReuse.canReuse(video, DownloadOptions(playlistMode = PlaylistMode.SELECTED)))
    }

    @Test
    fun fallbackOnlyForFailedUncancelledCachedAttemptBeforeTransfer() {
        assertTrue(InfoJsonReuse.shouldFallback(usedInfoJson = true, success = false, cancelled = false, transferStarted = false))
        assertFalse(InfoJsonReuse.shouldFallback(true, true, false, false))
        assertFalse(InfoJsonReuse.shouldFallback(true, false, true, false))
        assertFalse(InfoJsonReuse.shouldFallback(true, false, false, true))
        assertFalse(InfoJsonReuse.shouldFallback(false, false, false, false))
    }
}
