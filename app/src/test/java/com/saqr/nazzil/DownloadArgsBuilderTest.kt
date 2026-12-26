package com.saqr.nazzil

import com.saqr.nazzil.engine.AudioFormat
import com.saqr.nazzil.engine.Container
import com.saqr.nazzil.engine.DownloadArgsBuilder
import com.saqr.nazzil.engine.DownloadOptions
import com.saqr.nazzil.engine.PlaylistMode
import com.saqr.nazzil.engine.QualityPreset
import com.saqr.nazzil.engine.Recode
import com.saqr.nazzil.engine.SponsorMode
import com.saqr.nazzil.engine.SubConvert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadArgsBuilderTest {
    private val archive = "/data/user/0/com.saqr.nazzil/files/archive.txt"
    private val temp = "/data/user/0/com.saqr.nazzil/cache/ytdlp-tmp"
    private val outDir = "/storage/emulated/0/Download/Nazzil"

    private fun opts(block: DownloadOptions.() -> DownloadOptions = { this }) =
        DownloadOptions(outputDir = outDir).block()

    private fun build(o: DownloadOptions = opts()) = DownloadArgsBuilder.build(o, archive, temp)

    private fun List<String>.after(flag: String): String? {
        val i = indexOf(flag)
        return if (i >= 0 && i + 1 < size) this[i + 1] else null
    }

    @Test
    fun defaultBuildHasBaseFlagsAndPaths() {
        val args = build().args
        assertEquals("--ignore-config", args[0])
        assertEquals("--newline", args[1])
        assertTrue(args.contains("--no-playlist"))
        assertFalse(args.contains("--yes-playlist"))
        assertEquals("bestvideo*+bestaudio/best", args.after("-f"))
        assertEquals("mp4", args.after("--merge-output-format"))
        val pIndexes = args.withIndex().filter { it.value == "-P" }.map { it.index }
        assertEquals(2, pIndexes.size)
        assertEquals("home:$outDir", args[pIndexes[0] + 1])
        assertEquals("temp:$temp", args[pIndexes[1] + 1])
        assertEquals("%(title)s.%(ext)s", args.after("-o"))
        assertEquals("170", args.after("--trim-filenames"))
        assertEquals("10", args.after("--retries"))
        assertTrue(args.contains("--no-overwrites"))
        assertTrue(args.contains("--embed-thumbnail"))
        assertTrue(args.contains("--embed-metadata"))
        assertTrue(args.contains("--embed-chapters"))
        assertFalse(args.contains("-x"))
        assertFalse(args.contains("--write-subs"))
        assertFalse(args.contains("--cookies"))
        assertFalse(args.any { it.startsWith("http://") || it.startsWith("https://") })
    }

    @Test
    fun resolutionPresetsPreferShorterSideThroughSort() {
        val p1080 = build(opts { copy(quality = QualityPreset.P1080) }).args
        val p720 = build(opts { copy(quality = QualityPreset.P720) }).args
        val p480 = build(opts { copy(quality = QualityPreset.P480) }).args
        assertEquals("bestvideo*+bestaudio/best", p1080.after("-f"))
        assertEquals("bestvideo*+bestaudio/best", p720.after("-f"))
        assertEquals("bestvideo*+bestaudio/best", p480.after("-f"))
        assertEquals("res:1080,fps,vcodec:h264", p1080[p1080.indexOf("-S") + 1])
        assertEquals("res:720,fps,vcodec:h264", p720[p720.indexOf("-S") + 1])
        assertEquals("res:480,fps,vcodec:h264", p480[p480.indexOf("-S") + 1])
    }

    @Test
    fun audioExtractionNeverRecodesVideoContainer() {
        val args = build(opts {
            copy(extractAudio = true, audioFormat = AudioFormat.MP3, recode = Recode.WEBM)
        }).args
        assertTrue(args.contains("-x"))
        assertFalse(args.contains("--recode-video"))
        assertFalse(args.contains("--merge-output-format"))
        assertEquals("MP3 · Best", build(opts {
            copy(extractAudio = true, audioFormat = AudioFormat.MP3, recode = Recode.WEBM, container = Container.MKV)
        }).displayQuality)
    }

    @Test
    fun autoContainerOmitsMergeFormat() {
        val args = build(opts { copy(container = Container.AUTO) }).args
        assertNull(args.after("--merge-output-format"))
    }

    @Test
    fun audioPresetMp3BuildsExtractionArgs() {
        val built = build(opts { copy(quality = QualityPreset.AUDIO_MP3, audioFormat = AudioFormat.MP3, audioQuality = 0) })
        val args = built.args
        assertEquals("bestaudio/best", args.after("-f"))
        assertTrue(args.contains("-x"))
        assertEquals("mp3", args.after("--audio-format"))
        assertEquals("0", args.after("--audio-quality"))
        assertNull(args.after("--merge-output-format"))
        assertEquals("MP3 · Best", built.displayQuality)
    }

    @Test
    fun audioPresetUsesSelectedSourceFormatAndChosenFormat() {
        val args = build(opts {
            copy(quality = QualityPreset.AUDIO_M4A, audioFormat = AudioFormat.OPUS, audioQuality = 3, selectedFormatId = "251")
        }).args
        assertEquals("251", args.after("-f"))
        assertEquals("opus", args.after("--audio-format"))
        assertEquals("3", args.after("--audio-quality"))
    }

    @Test
    fun customExpressionOverridesPresetSelector() {
        val args = build(opts { copy(quality = QualityPreset.P1080, customFormatExpr = "bestaudio[ext=m4a]") }).args
        assertEquals("bestaudio[ext=m4a]", args.after("-f"))
        assertFalse(args.contains("-x"))
    }

    @Test
    fun customSelectedCombinedFormatUsesIdDirectly() {
        val built = build(opts { copy(quality = QualityPreset.CUSTOM, selectedFormatId = "22") })
        assertEquals("22", built.args.after("-f"))
        assertEquals("Custom (#22) · MP4", built.displayQuality)
    }

    @Test
    fun customSelectedVideoOnlyFormatAddsBestAudio() {
        val args = build(opts {
            copy(quality = QualityPreset.CUSTOM, selectedFormatId = "137", selectedFormatVideoOnly = true)
        }).args
        assertEquals("137+bestaudio/best", args.after("-f"))
    }

    @Test
    fun customWithoutSelectionFallsBackToBest() {
        val args = build(opts { copy(quality = QualityPreset.CUSTOM) }).args
        assertEquals("bestvideo*+bestaudio/best", args.after("-f"))
    }

    @Test
    fun extractAudioOnVideoPresetSwitchesToAudioSelector() {
        val built = build(opts {
            copy(quality = QualityPreset.P1080, extractAudio = true, audioFormat = AudioFormat.FLAC, audioQuality = 2)
        })
        val args = built.args
        assertEquals("bestaudio/best", args.after("-f"))
        assertTrue(args.contains("-x"))
        assertEquals("flac", args.after("--audio-format"))
        assertEquals("2", args.after("--audio-quality"))
        assertNull(args.after("--merge-output-format"))
        assertEquals("FLAC · Q2", built.displayQuality)
    }

    @Test
    fun extractAudioUsesSelectedSourceId() {
        val args = build(opts {
            copy(extractAudio = true, audioFormat = AudioFormat.WAV, selectedFormatId = "251", selectedFormatVideoOnly = false)
        }).args
        assertEquals("251", args.after("-f"))
        assertTrue(args.contains("-x"))
        assertEquals("wav", args.after("--audio-format"))
    }

    @Test
    fun customExpressionWinsEvenWithExtractAudio() {
        val args = build(opts { copy(extractAudio = true, customFormatExpr = "bestaudio/best", quality = QualityPreset.BEST) }).args
        assertEquals("bestaudio/best", args.after("-f"))
        assertTrue(args.contains("-x"))
    }

    @Test
    fun subtitlesArgs() {
        val args = build(opts {
            copy(writeSubs = true, writeAutoSubs = true, subLangs = "ar,en", embedSubs = true, convertSubs = SubConvert.SRT)
        }).args
        assertTrue(args.contains("--write-subs"))
        assertTrue(args.contains("--write-auto-subs"))
        assertEquals("ar,en", args.after("--sub-langs"))
        assertTrue(args.contains("--embed-subs"))
        assertEquals("srt", args.after("--convert-subs"))
    }

    @Test
    fun embedSubsImpliesWriteSubs() {
        val args = build(opts { copy(embedSubs = true) }).args
        assertTrue(args.contains("--write-subs"))
        assertEquals("ar,en", args.after("--sub-langs"))
    }

    @Test
    fun noSubtitleArgsByDefault() {
        val args = build().args
        for (flag in listOf("--write-subs", "--write-auto-subs", "--sub-langs", "--embed-subs", "--convert-subs")) {
            assertFalse(flag, args.contains(flag))
        }
    }

    @Test
    fun embedFlagsCanBeTurnedOff() {
        val args = build(opts { copy(embedThumbnail = false, embedMetadata = false, embedChapters = false) }).args
        for (flag in listOf("--embed-thumbnail", "--embed-metadata", "--embed-chapters")) {
            assertFalse(flag, args.contains(flag))
        }
    }

    @Test
    fun thumbnailMetadataChapterFlags() {
        val args = build(opts {
            copy(writeThumbnail = true, embedThumbnail = true, writeInfoJson = true, embedMetadata = true, embedChapters = true, splitChapters = true)
        }).args
        for (flag in listOf("--write-thumbnail", "--embed-thumbnail", "--write-info-json", "--embed-metadata", "--embed-chapters", "--split-chapters")) {
            assertTrue(flag, args.contains(flag))
        }
    }

    @Test
    fun sponsorBlockModes() {
        val mark = build(opts { copy(sponsorMode = SponsorMode.MARK, sponsorCategories = listOf("sponsor", "selfpromo")) }).args
        assertEquals("sponsor,selfpromo", mark.after("--sponsorblock-mark"))
        assertFalse(mark.contains("--sponsorblock-remove"))

        val remove = build(opts { copy(sponsorMode = SponsorMode.REMOVE, sponsorCategories = listOf("intro", "outro")) }).args
        assertEquals("intro,outro", remove.after("--sponsorblock-remove"))
        assertFalse(remove.contains("--sponsorblock-mark"))

        val off = build(opts { copy(sponsorMode = SponsorMode.OFF, sponsorCategories = listOf("sponsor")) }).args
        assertTrue(off.contains("--no-sponsorblock"))
        assertFalse(off.any { it.startsWith("--sponsorblock-mark") || it.startsWith("--sponsorblock-remove") })

        val empty = build(opts { copy(sponsorMode = SponsorMode.MARK, sponsorCategories = emptyList()) }).args
        assertFalse(empty.any { it.startsWith("--sponsorblock") })
    }

    @Test
    fun playlistFlagsFollowMode() {
        assertTrue(build(opts { copy(playlistMode = PlaylistMode.NONE) }).args.contains("--no-playlist"))
        assertTrue(build(opts { copy(playlistMode = PlaylistMode.CURRENT, isPlaylistUrl = true) }).args.contains("--no-playlist"))
        val all = build(opts { copy(playlistMode = PlaylistMode.ALL, isPlaylistUrl = true) }).args
        assertTrue(all.contains("--yes-playlist"))
        assertNull(all.after("--playlist-items"))
        val selected = build(opts {
            copy(playlistMode = PlaylistMode.SELECTED, isPlaylistUrl = true, playlistItems = listOf(5, 2, 5, 9))
        }).args
        assertTrue(selected.contains("--yes-playlist"))
        assertEquals("2,5,9", selected.after("--playlist-items"))
        val selectedEmpty = build(opts { copy(playlistMode = PlaylistMode.SELECTED, playlistItems = emptyList()) }).args
        assertTrue(selectedEmpty.contains("--yes-playlist"))
        assertNull(selectedEmpty.after("--playlist-items"))
    }

    @Test
    fun reverseOnlyAppliesToPlaylists() {
        assertTrue(build(opts { copy(playlistMode = PlaylistMode.ALL, playlistReverse = true) }).args.contains("--playlist-reverse"))
        assertFalse(build(opts { copy(playlistMode = PlaylistMode.NONE, playlistReverse = true) }).args.contains("--playlist-reverse"))
        assertFalse(build(opts { copy(playlistMode = PlaylistMode.CURRENT, playlistReverse = true) }).args.contains("--playlist-reverse"))
    }

    @Test
    fun playlistFolderPrefixesTemplateForFullOrSelectedPlaylist() {
        val allTemplate = build(opts { copy(playlistMode = PlaylistMode.ALL, playlistFolder = true) }).args.after("-o")
        assertEquals("%(playlist_title)s/%(title)s.%(ext)s", allTemplate)
        val selectedTemplate = build(opts {
            copy(playlistMode = PlaylistMode.SELECTED, playlistFolder = true, outputTemplate = "%(title)s.%(ext)s")
        }).args.after("-o")
        assertEquals("%(playlist_title)s/%(title)s.%(ext)s", selectedTemplate)
        val noneTemplate = build(opts { copy(playlistMode = PlaylistMode.NONE, playlistFolder = true) }).args.after("-o")
        assertEquals("%(title)s.%(ext)s", noneTemplate)
        val currentTemplate = build(opts { copy(playlistMode = PlaylistMode.CURRENT, playlistFolder = true) }).args.after("-o")
        assertEquals("%(title)s.%(ext)s", currentTemplate)
    }

    @Test
    fun archiveOverwriteAndFilenameOptions() {
        val on = build(opts { copy(downloadArchive = true, restrictFilenames = true, noOverwrites = true) }).args
        assertEquals(archive, on.after("--download-archive"))
        assertTrue(on.contains("--restrict-filenames"))
        assertTrue(on.contains("--no-overwrites"))
        val off = build(opts { copy(downloadArchive = false, restrictFilenames = false, noOverwrites = false) }).args
        assertNull(off.after("--download-archive"))
        assertFalse(off.contains("--restrict-filenames"))
        assertFalse(off.contains("--no-overwrites"))
    }

    @Test
    fun sanitizesTemplate() {
        assertEquals("%(title)s.%(ext)s", DownloadArgsBuilder.sanitizeTemplate(""))
        assertEquals("%(title)s.%(ext)s", DownloadArgsBuilder.sanitizeTemplate("   "))
        assertEquals("%(title)s.%(ext)s", DownloadArgsBuilder.sanitizeTemplate(".."))
        assertEquals("etc/x", DownloadArgsBuilder.sanitizeTemplate("  /etc/../x  "))
        assertEquals("a/b", DownloadArgsBuilder.sanitizeTemplate("a/./b"))
        assertEquals("evil/title.%(ext)s", DownloadArgsBuilder.sanitizeTemplate("..\\..\\evil\\\\title.%(ext)s"))
        assertEquals("x/%(title)s.%(ext)s", DownloadArgsBuilder.sanitizeTemplate("../../x/%(title)s.%(ext)s"))
        assertEquals("%(title)s x.%(ext)s", DownloadArgsBuilder.sanitizeTemplate("%(title)s\nx.%(ext)s"))
    }

    @Test
    fun infoJsonFileAddsLoadInfoJsonOption() {
        val withInfo = build(opts { copy(infoJsonFile = " /tmp/info.json ") }).args
        assertEquals("/tmp/info.json", withInfo.after("--load-info-json"))
        assertFalse(build(opts { copy(infoJsonFile = "  ") }).args.contains("--load-info-json"))
        assertFalse(build().args.contains("--load-info-json"))
    }

    @Test
    fun sanitizedTemplateIsUsedInArgs() {
        val args = build(opts { copy(outputTemplate = "/etc/../x/%(title)s") }).args
        assertEquals("etc/x/%(title)s", args.after("-o"))
    }

    @Test
    fun networkPerformanceSectionsAndAriaArgs() {
        val args = build(opts {
            copy(
                downloadSections = "*00:00:10-00:00:30", maxFilesizeMb = 25, concurrentFragments = 4,
                limitRateKib = 500, retries = 3, proxy = "socks5://127.0.0.1:1080", useAria2 = true,
            )
        }).args
        assertEquals("*00:00:10-00:00:30", args.after("--download-sections"))
        assertEquals("25M", args.after("--max-filesize"))
        assertEquals("4", args.after("-N"))
        assertEquals("500K", args.after("--limit-rate"))
        assertEquals("3", args.after("--retries"))
        assertEquals("socks5://127.0.0.1:1080", args.after("--proxy"))
        assertEquals("libaria2c.so", args.after("--downloader"))
    }

    @Test
    fun skipsBlankAndInvalidNumericOptions() {
        val args = build(opts {
            copy(downloadSections = "  ", maxFilesizeMb = 0, concurrentFragments = 0, limitRateKib = -5, proxy = "   ", retries = -3)
        }).args
        assertNull(args.after("--download-sections"))
        assertNull(args.after("--max-filesize"))
        assertNull(args.after("-N"))
        assertNull(args.after("--limit-rate"))
        assertNull(args.after("--proxy"))
        assertEquals("0", args.after("--retries"))
    }

    @Test
    fun cookiesFileAddsCookiesFlag() {
        assertEquals("/data/cookies.txt", build(opts { copy(cookiesFile = "/data/cookies.txt") }).args.after("--cookies"))
        assertNull(build(opts { copy(cookiesFile = null) }).args.after("--cookies"))
        assertNull(build(opts { copy(cookiesFile = "  ") }).args.after("--cookies"))
    }

    @Test
    fun extraArgsAreTokenizedAndAppendedLast() {
        val args = build(opts { copy(extraArgs = "--user-agent \"My Agent/1.0\" --add-header 'X-Test: a b'") }).args
        assertEquals(listOf("--user-agent", "My Agent/1.0", "--add-header", "X-Test: a b"), args.takeLast(4))
        val plain = build(opts { copy(extraArgs = "   ") }).args
        assertEquals("170", plain.after("--trim-filenames"))
    }

    @Test
    fun displayQualityLabels() {
        assertEquals("Best · MP4", build(opts()).displayQuality)
        assertEquals("1080p · MP4", build(opts { copy(quality = QualityPreset.P1080) }).displayQuality)
        assertEquals("720p", build(opts { copy(quality = QualityPreset.P720, container = Container.AUTO) }).displayQuality)
        assertEquals("480p · MKV", build(opts { copy(quality = QualityPreset.P480, container = Container.MKV) }).displayQuality)
        assertEquals("1080p · MP4 → MKV", build(opts { copy(quality = QualityPreset.P1080, recode = Recode.MKV) }).displayQuality)
        assertEquals("M4A · Best", build(opts { copy(quality = QualityPreset.AUDIO_M4A, audioFormat = AudioFormat.M4A) }).displayQuality)
        assertEquals("Custom", build(opts { copy(quality = QualityPreset.CUSTOM, customFormatExpr = "best") }).displayQuality)
    }

    @Test
    fun automaticFormatSelectionPrefersH264() {
        val expected = mapOf(
            QualityPreset.BEST to "res,fps,vcodec:h264",
            QualityPreset.P1080 to "res:1080,fps,vcodec:h264",
            QualityPreset.P720 to "res:720,fps,vcodec:h264",
            QualityPreset.P480 to "res:480,fps,vcodec:h264",
        )
        for ((quality, sort) in expected) {
            val args = build(opts { copy(quality = quality) }).args
            val index = args.indexOf("-S")
            assertTrue("$quality should pass -S", index >= 0)
            assertEquals(sort, args[index + 1])
        }
    }

    @Test
    fun explicitAndAudioSelectionSkipH264Sort() {
        assertFalse(build(opts { copy(quality = QualityPreset.CUSTOM, selectedFormatId = "22") }).args.contains("-S"))
        assertFalse(build(opts { copy(customFormatExpr = "bestvideo[height<=720]+bestaudio") }).args.contains("-S"))
        assertFalse(build(opts { copy(quality = QualityPreset.AUDIO_MP3) }).args.contains("-S"))
        assertFalse(build(opts { copy(extractAudio = true) }).args.contains("-S"))
    }
}
