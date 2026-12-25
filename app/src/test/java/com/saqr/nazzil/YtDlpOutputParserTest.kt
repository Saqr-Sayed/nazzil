package com.saqr.nazzil

import com.saqr.nazzil.engine.DownloadPhase
import com.saqr.nazzil.engine.YtDlpOutputParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YtDlpOutputParserTest {
    private val mib = 1024L * 1024L

    @Test
    fun parsesPercentSizeSpeedAndEta() {
        val state = com.saqr.nazzil.engine.ParserState()
        val u = YtDlpOutputParser.parse("[download]  45.2% of ~ 10.00MiB at 1.23MiB/s ETA 01:02:03", state)!!
        assertEquals(45.2f, u.progress!!, 0.01f)
        assertEquals((10.0 * mib).toLong(), u.sizeBytes)
        assertEquals((1.23 * mib).toLong(), u.speedBytesPerSec)
        assertEquals(3723L, u.etaSeconds)
        assertEquals(DownloadPhase.DOWNLOADING, u.status)
        assertNull(u.finalPath)
    }

    @Test
    fun parsesEtasAndFragmentSuffix() {
        val a = YtDlpOutputParser.parse("[download]  10.5% of ~ 1.00GiB at 5.00MiB/s ETA 03:00 (frag 10/100)")!!
        assertEquals(10.105f, a.progress!!, 0.01f)
        assertEquals(180L, a.etaSeconds)
        val b = YtDlpOutputParser.parse("[download]  50.0% of ~ 2.00MiB at 1.00MiB/s ETA 00:12 (frag 5/20)")!!
        assertEquals(27.5f, b.progress!!, 0.01f)
        assertEquals(12L, b.etaSeconds)
        assertEquals((2.0 * mib).toLong(), b.sizeBytes)
    }

    @Test
    fun fragmentProgressFollowsFragmentIndexAndNeverRegresses() {
        val state = com.saqr.nazzil.engine.ParserState()
        fun p(line: String) = YtDlpOutputParser.parse(line, state)!!.progress!!
        val a = p("[download] 100.0% of ~ 712.00B at 184.79B/s ETA 00:00 (frag 0/8)")
        assertEquals(12.5f, a, 0.01f)
        val b = p("[download]   6.2% of ~ 11.12KiB at 184.79B/s ETA 00:00 (frag 1/8)")
        assertEquals(13.275f, b, 0.01f)
        val c = p("[download]  12.5% of ~ 14.81MiB at 405.60KiB/s ETA 00:01 (frag 2/8)")
        assertEquals(26.5625f, c, 0.01f)
        assertTrue(c > b && b > a)
        // A revised estimate for the same fragment must not pull the bar backwards.
        val d = p("[download]   5.0% of ~ 15.00MiB at 400.00KiB/s ETA 00:02 (frag 2/8)")
        assertEquals(c, d, 0.01f)
        val e = p("[download]  50.0% of ~ 15.00MiB at 400.00KiB/s ETA 00:02 (frag 9/8)")
        assertEquals(100f, e, 0.01f)
    }

    @Test
    fun splitFormatsShareProgressWithoutGoingBackwards() {
        val state = com.saqr.nazzil.engine.ParserState()
        fun p(line: String) = YtDlpOutputParser.parse(line, state)!!.progress!!
        assertEquals(0f, p("[info] abc: Downloading 1 format(s): 616+251"), 0.01f)
        YtDlpOutputParser.parse("[download] Destination: /tmp/Video.f616.mp4", state)
        assertEquals(25f, p("[download]  50.0% of ~ 20.00MiB at 1.00MiB/s ETA 00:10"), 0.01f)
        assertEquals(50f, p("[download] 100% of 24.84MiB in 00:34 at 728.39KiB/s"), 0.01f)
        val second = YtDlpOutputParser.parse("[download] Destination: /tmp/Video.f251.m4a", state)!!
        assertEquals(50f, second.progress!!, 0.01f)
        assertEquals(75f, p("[download]  50.0% of ~ 700.00KiB at 300.00KiB/s ETA 00:01"), 0.01f)
        assertEquals(100f, p("[download] 100.0% of 699.77KiB at 522.78KiB/s ETA 00:00"), 0.01f)
    }

    @Test
    fun playlistItemsKeepSplitFormatWeights() {
        val state = com.saqr.nazzil.engine.ParserState()
        fun p(line: String) = YtDlpOutputParser.parse(line, state)!!.progress!!
        p("[download] Downloading item 1 of 2")
        p("[info] one: Downloading 1 format(s): 137+140")
        assertEquals(12.5f, p("[download]  50.0% of ~ 1.00MiB at 1.00MiB/s ETA 00:01"), 0.01f)
        assertEquals(25f, p("[download] 100% of 1.00MiB in 00:01 at 1.00MiB/s"), 0.01f)
        val item2 = YtDlpOutputParser.parse("[download] Downloading item 2 of 2", state)!!
        assertEquals(50f, item2.progress!!, 0.01f)
        p("[info] two: Downloading 1 format(s): 18")
        assertEquals(99f, p("[download] 100% of 1.00MiB in 00:01 at 1.00MiB/s"), 0.01f)
    }

    @Test
    fun parsesCompletedDownloadLineWithoutSpeed() {
        val u = YtDlpOutputParser.parse("[download] 100% of 3.44MiB in 00:05")!!
        assertEquals(100f, u.progress!!, 0.01f)
        assertEquals((3.44 * mib).toLong(), u.sizeBytes)
        assertNull(u.speedBytesPerSec)
        assertNull(u.etaSeconds)
    }

    @Test
    fun handlesUnknownEta() {
        val u = YtDlpOutputParser.parse("[download]  5.0% of ~ 10.00MiB at 1.00MiB/s ETA Unknown")!!
        assertEquals(5f, u.progress!!, 0.01f)
        assertEquals((1.0 * mib).toLong(), u.speedBytesPerSec)
        assertNull(u.etaSeconds)
    }

    @Test
    fun tracksPlaylistOverallProgress() {
        val state = com.saqr.nazzil.engine.ParserState()
        val item1 = YtDlpOutputParser.parse("[download] Downloading item 1 of 5", state)!!
        assertEquals(1, item1.playlistIndex)
        assertEquals(5, item1.playlistCount)
        assertEquals(0f, item1.progress!!, 0.01f)

        assertEquals(10f, YtDlpOutputParser.parse("[download]  50.0% of ~ 1.00MiB at 1.00MiB/s ETA 00:01", state)!!.progress!!, 0.01f)
        assertEquals(20f, YtDlpOutputParser.parse("[download] 100% of 1.00MiB in 00:01", state)!!.progress!!, 0.01f)

        val item2 = YtDlpOutputParser.parse("[download] Downloading item 2 of 5", state)!!
        assertEquals(2, item2.playlistIndex)
        assertEquals(5, item2.playlistCount)
        assertEquals(20f, item2.progress!!, 0.01f)
        val mid2 = YtDlpOutputParser.parse("[download]  50.0% of ~ 1.00MiB at 1.00MiB/s ETA 00:01", state)!!
        assertEquals(30f, mid2.progress!!, 0.01f)
        assertEquals(39.98f, YtDlpOutputParser.parse("[download]  99.9% of ~ 1.00MiB at 1.00MiB/s ETA 00:01", state)!!.progress!!, 0.01f)
    }

    @Test
    fun overallProgressCapsAt99AndHandlesInvalidArguments() {
        assertEquals(99f, YtDlpOutputParser.overallProgress(100f, 5, 5), 0.001f)
        assertEquals(30f, YtDlpOutputParser.overallProgress(50f, 2, 5), 0.001f)
        assertEquals(50f, YtDlpOutputParser.overallProgress(50f, 0, 5), 0.001f)
        assertEquals(50f, YtDlpOutputParser.overallProgress(50f, 2, 0), 0.001f)
        assertEquals(0f, YtDlpOutputParser.overallProgress(-10f, 0, 0), 0.001f)
        assertEquals(100f, YtDlpOutputParser.overallProgress(150f, 0, 0), 0.001f)
    }

    @Test
    fun destinationLineSetsPathAndIgnoresPartFiles() {
        val state = com.saqr.nazzil.engine.ParserState()
        val first = YtDlpOutputParser.parse("[download] Destination: /storage/emulated/0/Download/Nazzil/My Video [abc].f137.mp4", state)!!
        assertEquals("/storage/emulated/0/Download/Nazzil/My Video [abc].f137.mp4", first.finalPath)
        assertEquals(DownloadPhase.DOWNLOADING, first.status)
        val part = YtDlpOutputParser.parse("[download] Destination: /storage/emulated/0/Download/Nazzil/My Video [abc].f137.mp4.part", state)
        assertNotNull(part)
        assertNull(part!!.finalPath)
        assertEquals("/storage/emulated/0/Download/Nazzil/My Video [abc].f137.mp4", state.lastPath)
    }

    @Test
    fun alreadyDownloadedPathIsFinal() {
        val state = com.saqr.nazzil.engine.ParserState()
        val u = YtDlpOutputParser.parse("[download] /storage/emulated/0/Download/Nazzil/مقطع عربي [x1].mp4 has already been downloaded", state)!!
        assertEquals("/storage/emulated/0/Download/Nazzil/مقطع عربي [x1].mp4", u.finalPath)
        assertEquals("/storage/emulated/0/Download/Nazzil/مقطع عربي [x1].mp4", state.lastPath)
    }

    @Test
    fun alreadyDownloadedAndMergedVariant() {
        val u = YtDlpOutputParser.parse("[download] /tmp/out.mp4 has already been downloaded and merged")!!
        assertEquals("/tmp/out.mp4", u.finalPath)
    }

    @Test
    fun mergerLineProducesFinalPathAndProcessingState() {
        val state = com.saqr.nazzil.engine.ParserState()
        YtDlpOutputParser.parse("[download] Destination: /storage/emulated/0/Download/Nazzil/Title [id].f137.mp4", state)
        YtDlpOutputParser.parse("[download] Destination: /storage/emulated/0/Download/Nazzil/Title [id].f140.m4a", state)
        val u = YtDlpOutputParser.parse("[Merger] Merging formats into \"/storage/emulated/0/Download/Nazzil/Title [id].mp4\"", state)!!
        assertEquals("/storage/emulated/0/Download/Nazzil/Title [id].mp4", u.finalPath)
        assertEquals("/storage/emulated/0/Download/Nazzil/Title [id].mp4", state.lastPath)
        assertEquals(DownloadPhase.PROCESSING, u.status)
        assertTrue(u.isPostProcessing)
    }

    @Test
    fun extractAudioDestinationIsFinal() {
        val u = YtDlpOutputParser.parse("[ExtractAudio] Destination: /storage/emulated/0/Download/Nazzil/Song [id].mp3")!!
        assertEquals("/storage/emulated/0/Download/Nazzil/Song [id].mp3", u.finalPath)
        assertEquals(DownloadPhase.PROCESSING, u.status)
        assertTrue(u.isPostProcessing)
    }

    @Test
    fun postProcessorLinesReportProcessing() {
        val lines = listOf(
            "[EmbedThumbnail] Adding thumbnail to \"/storage/emulated/0/Download/Nazzil/v.mp4\"",
            "[EmbedSubtitle] Adding subtitles to \"/storage/emulated/0/Download/Nazzil/v.mp4\"",
            "[Metadata] Adding metadata to \"/storage/emulated/0/Download/Nazzil/v.mp4\"",
            "[VideoConvertor] Converting video from mp4 to mkv",
            "[VideoRemuxer] Remuxing video from mp4 to mkv",
            "[SponsorBlock] Removing segments: [intro]",
            "[ModifyChapters] Removing chapters",
            "[FixupM4a] Correcting container of \"/tmp/a.m4a\"",
        )
        for (line in lines) {
            val u = YtDlpOutputParser.parse(line)
            assertNotNull("expected update for: $line", u)
            assertEquals("line: $line", DownloadPhase.PROCESSING, u!!.status)
            assertTrue("line: $line", u.isPostProcessing)
        }
    }

    @Test
    fun moveFilesUpdatesFinalPath() {
        val state = com.saqr.nazzil.engine.ParserState()
        val u = YtDlpOutputParser.parse("[MoveFiles] Moving file \"/tmp/a.mp4\" to \"/storage/emulated/0/Download/Nazzil/b.mp4\"", state)!!
        assertEquals("/storage/emulated/0/Download/Nazzil/b.mp4", u.finalPath)
        assertEquals("/storage/emulated/0/Download/Nazzil/b.mp4", state.lastPath)
        assertTrue(u.isPostProcessing)
    }

    @Test
    fun quotedPathInMergerIsUnwrapped() {
        val u = YtDlpOutputParser.parse("[Merger] Merging formats into \"/storage/emulated/0/Download/Nazzil/A \\\"quoted\\\" title.mp4\"")!!
        assertEquals("/storage/emulated/0/Download/Nazzil/A \"quoted\" title.mp4", u.finalPath)
    }

    @Test
    fun errorAndNoiseLinesReturnNull() {
        val state = com.saqr.nazzil.engine.ParserState()
        val noise = listOf(
            "[download] Got error: HTTP Error 403: Forbidden",
            "[download] Retrying fragment 1 (1/10)...",
            "[download] Downloading video 1 of 3",
            "ERROR: unable to download video data: HTTP Error 403",
            "WARNING: falling back to generic extractor",
            "",
            "   ",
        )
        for (line in noise) {
            assertNull("expected null for: $line", YtDlpOutputParser.parse(line, state))
        }
        assertNull(state.lastPath)
    }

    @Test
    fun stripsAnsiEscapeSequences() {
        val u = YtDlpOutputParser.parse("\u001B[0;32m[download]\u001B[0m  25.0% of ~ 4.00MiB at 2.00MiB/s ETA 00:02")!!
        assertEquals(25f, u.progress!!, 0.01f)
        assertEquals((4.0 * mib).toLong(), u.sizeBytes)
    }

    @Test
    fun parsesAria2cProgressLine() {
        val u = YtDlpOutputParser.parse("[#2089b0 1.2MiB/10MiB(12%) CN:1 DL:1.2MiB ETA:8s]")!!
        assertEquals(12f, u.progress!!, 0.01f)
        assertEquals((10.0 * mib).toLong(), u.sizeBytes)
        assertEquals((1.2 * mib).toLong(), u.speedBytesPerSec)
        assertEquals(8L, u.etaSeconds)
        assertEquals(DownloadPhase.DOWNLOADING, u.status)
        assertFalse(u.isPostProcessing)
    }

    @Test
    fun parsesPlainDecimalUnits() {
        val u = YtDlpOutputParser.parse("[download]  10.0% of ~ 10.00MB at 2.00MB/s ETA 00:05")!!
        assertEquals(10_000_000L, u.sizeBytes)
        assertEquals(2_000_000L, u.speedBytesPerSec)
    }

    @Test
    fun itemLineWithoutPlaylistDoesNotChangeOverallPercent() {
        val state = com.saqr.nazzil.engine.ParserState()
        val u = YtDlpOutputParser.parse("[download]  50.0% of ~ 1.00MiB at 1.00MiB/s ETA 00:01", state)!!
        assertEquals(50f, u.progress!!, 0.01f)
        assertNull(u.playlistIndex)
        assertNull(u.playlistCount)
    }
}
