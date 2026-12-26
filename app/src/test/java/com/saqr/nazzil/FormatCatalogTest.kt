package com.saqr.nazzil

import com.saqr.nazzil.engine.FormatCatalog
import com.saqr.nazzil.engine.FormatInfo
import com.saqr.nazzil.engine.QualityPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatCatalogTest {
    private fun video(
        id: String, ext: String = "mp4", vcodec: String? = "avc1.640028", acodec: String? = "none",
        height: Int? = 1080, fps: Double? = 30.0, tbr: Double? = 2000.0,
        filesize: Long? = null, approx: Long? = null, note: String? = null,
        protocol: String? = "https", width: Int? = 1920,
    ) = FormatInfo(
        format_id = id, ext = ext, vcodec = vcodec, acodec = acodec, width = width, height = height,
        fps = fps, tbr = tbr, filesize = filesize, filesize_approx = approx, format_note = note, protocol = protocol,
    )

    private fun audio(id: String, ext: String = "m4a", acodec: String? = "mp4a.40.2", abr: Double? = 128.0, filesize: Long? = null)
        = FormatInfo(format_id = id, ext = ext, vcodec = "none", acodec = acodec, abr = abr, filesize = filesize)

    private val sample = listOf(
        video("137", tbr = 2500.0, filesize = 50_000_000),
        video("248", ext = "webm", vcodec = "vp9", tbr = 1800.0),
        video("299", fps = 60.0, tbr = 4000.0),
        video("22", vcodec = "avc1.64001F", acodec = "mp4a.40.2", height = 720, tbr = 1500.0, filesize = 20_000_000, approx = 21_000_000),
        video("18", vcodec = "avc1.42001E", acodec = "mp4a.40.2", height = 360, width = 640, tbr = 600.0, fps = 30.0),
        audio("140", abr = 128.0, filesize = 2_000_000),
        audio("140b", abr = 130.0),
        audio("251", ext = "webm", acodec = "opus", abr = 160.0),
        audio("139", abr = 48.0),
        video("sb0", ext = "mhtml", protocol = "mhtml", vcodec = null, acodec = null),
        video("sb1", note = "storyboard", vcodec = "none", acodec = "none"),
    )

    @Test
    fun detectsVideoAndAudioPresence() {
        assertTrue(FormatCatalog.hasVideo(video("1")))
        assertTrue(FormatCatalog.hasAudio(audio("2")))
        assertFalse(FormatCatalog.hasVideo(audio("2")))
        assertFalse(FormatCatalog.hasAudio(video("1")))
        assertFalse(FormatCatalog.hasVideo(FormatInfo(format_id = "x", vcodec = "none", acodec = "none")))
        assertFalse(FormatCatalog.hasAudio(FormatInfo(format_id = "x", vcodec = "none", acodec = "none")))
    }

    @Test
    fun buildsVideoThenAudioRowsSortedAndDeduped() {
        val rows = FormatCatalog.buildRows(sample)
        val videoIds = rows.filter { it.hasVideo }.map { it.formatId }
        val audioIds = rows.filter { it.isAudioOnly }.map { it.formatId }
        assertEquals(listOf("299", "137", "248", "22", "18"), videoIds)
        assertEquals(listOf("251", "140", "139"), audioIds)
        assertEquals(8, rows.size)
        assertFalse(rows.any { it.formatId.startsWith("sb") })
    }

    @Test
    fun rowDescribesFormat() {
        val rows = FormatCatalog.buildRows(sample)
        val f299 = rows.first { it.formatId == "299" }
        assertEquals("1080p60", f299.resolutionLabel)
        assertEquals("H.264", f299.codecLabel)
        assertTrue(f299.videoOnly)
        assertFalse(f299.isAudioOnly)
        assertTrue(f299.hasVideo)

        val f22 = rows.first { it.formatId == "22" }
        assertEquals("720p", f22.resolutionLabel)
        assertEquals("H.264 + AAC", f22.codecLabel)
        assertFalse(f22.videoOnly)
        assertEquals(20_000_000L, f22.sizeBytes)

        val f140 = rows.first { it.formatId == "140" }
        assertTrue(f140.isAudioOnly)
        assertFalse(f140.hasVideo)
        assertEquals("AAC", f140.codecLabel)
        assertEquals("Audio", f140.resolutionLabel)
        assertEquals(2_000_000L, f140.sizeBytes)
    }

    @Test
    fun usesApproximateSizeWhenExactMissing() {
        val rows = FormatCatalog.buildRows(listOf(video("a", filesize = null, approx = 9_500_000)))
        assertEquals(9_500_000L, rows.single().sizeBytes)
    }

    @Test
    fun selectorForFormats() {
        val rows = FormatCatalog.buildRows(sample)
        assertEquals("22", FormatCatalog.selectorForFormat(rows.first { it.formatId == "22" }))
        assertEquals("137+bestaudio/best", FormatCatalog.selectorForFormat(rows.first { it.formatId == "137" }))
        assertEquals("251", FormatCatalog.selectorForFormat(rows.first { it.formatId == "251" }))
    }

    @Test
    fun presetSelectors() {
        assertEquals("bestvideo*+bestaudio/best", FormatCatalog.presetSelector(QualityPreset.BEST))
        assertEquals("bestvideo*+bestaudio/best", FormatCatalog.presetSelector(QualityPreset.P1080))
        assertEquals("bestvideo*+bestaudio/best", FormatCatalog.presetSelector(QualityPreset.P720))
        assertEquals("bestvideo*+bestaudio/best", FormatCatalog.presetSelector(QualityPreset.P480))
        assertEquals("bestaudio/best", FormatCatalog.presetSelector(QualityPreset.AUDIO_MP3))
        assertEquals("bestaudio/best", FormatCatalog.presetSelector(QualityPreset.AUDIO_M4A))
        assertNull(FormatCatalog.presetSelector(QualityPreset.CUSTOM))
    }

    @Test
    fun resolutionPreferenceUsesShorterSideTargets() {
        assertEquals(1080, FormatCatalog.resolutionPreference(QualityPreset.P1080))
        assertEquals(720, FormatCatalog.resolutionPreference(QualityPreset.P720))
        assertEquals(480, FormatCatalog.resolutionPreference(QualityPreset.P480))
        assertNull(FormatCatalog.resolutionPreference(QualityPreset.BEST))
        assertNull(FormatCatalog.resolutionPreference(QualityPreset.AUDIO_MP3))
        assertNull(FormatCatalog.resolutionPreference(QualityPreset.CUSTOM))
    }

    @Test
    fun respectsRowLimit() {
        val many = (1..40).map { video("v$it", height = 100 + it, fps = 30.0, tbr = it.toDouble()) }
        val rows = FormatCatalog.buildRows(many)
        assertTrue(rows.size <= 20)
        assertEquals("v40", rows.first().formatId)
    }

    @Test
    fun emptyFormatsYieldNoRows() {
        assertTrue(FormatCatalog.buildRows(emptyList()).isEmpty())
    }

    @Test
    fun mapsCodecFamiliesForKnownStrings() {
        assertEquals("VP9", FormatCatalog.codecName("vp9"))
        assertEquals("AV1", FormatCatalog.codecName("av01.0.08M.08"))
        assertEquals("HEVC", FormatCatalog.codecName("hev1.1.6.L93.B0"))
        assertEquals("Opus", FormatCatalog.codecName("opus"))
        assertEquals("MP3", FormatCatalog.codecName("mp3"))
        assertNull(FormatCatalog.codecName("none"))
        assertNull(FormatCatalog.codecName(null))
    }

    @Test
    fun portraitFormatsUseStandardResolutionNames() {
        val rows = FormatCatalog.buildRows(
            listOf(
                video("270", width = 1080, height = 1920, tbr = 3000.0),
                video("232", width = 720, height = 1280, tbr = 2000.0),
                video("231", width = 480, height = 854, tbr = 1200.0),
                video("605", width = 360, height = 640, vcodec = "vp09.00.31.08", ext = "webm", tbr = 700.0),
                video("229", width = 240, height = 426, tbr = 400.0),
            )
        )
        assertEquals(listOf("1080p", "720p", "480p", "360p", "240p"), rows.map { it.resolutionLabel })

        val deduped = FormatCatalog.buildRows(
            listOf(
                video("a", width = 480, height = 854, tbr = 1200.0),
                video("b", width = 480, height = 854, tbr = 900.0),
            )
        )
        assertEquals(1, deduped.size)
        assertEquals("a", deduped.single().formatId)

        val fallback = FormatCatalog.buildRows(listOf(video("c", width = null, height = 720)))
        assertEquals("720p", fallback.single().resolutionLabel)
    }
}
