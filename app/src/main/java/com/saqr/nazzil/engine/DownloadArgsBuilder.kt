package com.saqr.nazzil.engine

data class BuiltArgs(val args: List<String>, val displayQuality: String)

object DownloadArgsBuilder {
    private const val TRIM_FILENAMES = "170"

    fun sanitizeTemplate(raw: String): String {
        val cleaned = raw.replace('\r', ' ').replace('\n', ' ').replace('\\', '/').trim()
        if (cleaned.isEmpty()) return DownloadOptions.DEFAULT_TEMPLATE
        val segments = cleaned.split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "." && it != ".." }
        return segments.joinToString("/").ifBlank { DownloadOptions.DEFAULT_TEMPLATE }
    }

    private fun isAudioMode(o: DownloadOptions): Boolean =
        o.extractAudio || o.quality == QualityPreset.AUDIO_MP3 || o.quality == QualityPreset.AUDIO_M4A

    private fun selector(o: DownloadOptions, audioMode: Boolean): String {
        if (o.customFormatExpr.isNotBlank()) return o.customFormatExpr.trim()
        if (audioMode) return o.selectedFormatId?.takeIf { it.isNotBlank() } ?: "bestaudio/best"
        if (o.quality == QualityPreset.CUSTOM) {
            val id = o.selectedFormatId?.takeIf { it.isNotBlank() }
                ?: return FormatCatalog.presetSelector(QualityPreset.BEST)!!
            return if (o.selectedFormatVideoOnly) "$id+bestaudio/best" else id
        }
        return FormatCatalog.presetSelector(o.quality) ?: FormatCatalog.presetSelector(QualityPreset.BEST)!!
    }

    fun displayQuality(o: DownloadOptions): String {
        if (isAudioMode(o)) {
            val suffix = if (o.audioQuality <= 0) "Best" else "Q${o.audioQuality.coerceAtMost(10)}"
            return "${o.audioFormat.displayName} · $suffix"
        }
        if (o.quality == QualityPreset.CUSTOM && o.customFormatExpr.isNotBlank()) return "Custom"
        val base = when (o.quality) {
            QualityPreset.BEST -> "Best"
            QualityPreset.P1080 -> "1080p"
            QualityPreset.P720 -> "720p"
            QualityPreset.P480 -> "480p"
            QualityPreset.CUSTOM -> o.selectedFormatId?.takeIf { it.isNotBlank() }?.let { "Custom (#$it)" } ?: "Best"
            QualityPreset.AUDIO_MP3, QualityPreset.AUDIO_M4A -> "Best"
        }
        val parts = mutableListOf(base)
        if (o.container != Container.AUTO) parts += o.container.ytName!!.uppercase()
        var label = parts.joinToString(" · ")
        if (o.recode != Recode.NONE) label += " → ${o.recode.ytName!!.uppercase()}"
        return label
    }

    fun build(o: DownloadOptions, archiveFile: String, tempDir: String): BuiltArgs {
        val args = mutableListOf<String>()
        args += "--ignore-config"
        val infoJson = o.infoJsonFile?.trim()
        if (!infoJson.isNullOrEmpty()) {
            args += "--load-info-json"
            args += infoJson
        }
        args += "--newline"

        val audioMode = isAudioMode(o)
        args += "-f"
        args += selector(o, audioMode)
        // Prefer H.264 at the same resolution: AV1/VP9 files often lack thumbnails in phone file managers.
        if (!audioMode && o.customFormatExpr.isBlank() && o.selectedFormatId.isNullOrBlank()) {
            val res = FormatCatalog.resolutionPreference(o.quality)
            args += "-S"
            args += if (res != null) "res:$res,fps,vcodec:h264" else "res,fps,vcodec:h264"
        }

        if (!audioMode && o.container != Container.AUTO) {
            args += "--merge-output-format"
            args += o.container.ytName!!
        }
        if (!audioMode && o.recode != Recode.NONE) {
            args += "--recode-video"
            args += o.recode.ytName!!
        }
        if (audioMode) {
            args += "-x"
            args += "--audio-format"
            args += o.audioFormat.ytName
            args += "--audio-quality"
            args += o.audioQuality.coerceIn(0, 10).toString()
        }

        // Subtitles
        if (o.writeSubs || o.embedSubs) args += "--write-subs"
        if (o.writeAutoSubs) args += "--write-auto-subs"
        if ((o.writeSubs || o.writeAutoSubs || o.embedSubs) && o.subLangs.isNotBlank()) {
            args += "--sub-langs"
            args += o.subLangs.trim()
        }
        if (o.embedSubs) args += "--embed-subs"
        if (o.convertSubs != SubConvert.NONE) {
            args += "--convert-subs"
            args += o.convertSubs.ytName!!
        }

        // Thumbnail, metadata and chapters
        if (o.writeThumbnail) args += "--write-thumbnail"
        if (o.embedThumbnail) args += "--embed-thumbnail"
        if (o.writeInfoJson) args += "--write-info-json"
        if (o.embedMetadata) args += "--embed-metadata"
        if (o.embedChapters) args += "--embed-chapters"
        if (o.splitChapters) args += "--split-chapters"

        // SponsorBlock
        when (o.sponsorMode) {
            SponsorMode.OFF -> args += "--no-sponsorblock"
            SponsorMode.MARK, SponsorMode.REMOVE -> {
                val cats = o.sponsorCategories.map { it.trim() }.filter { it.isNotEmpty() }
                if (cats.isNotEmpty()) {
                    args += if (o.sponsorMode == SponsorMode.MARK) "--sponsorblock-mark" else "--sponsorblock-remove"
                    args += cats.joinToString(",")
                }
            }
        }

        // Playlist
        val playlistOn = o.playlistMode == PlaylistMode.ALL || o.playlistMode == PlaylistMode.SELECTED
        args += if (playlistOn) "--yes-playlist" else "--no-playlist"
        if (o.playlistMode == PlaylistMode.SELECTED) {
            val items = o.playlistItems.filter { it > 0 }.distinct().sorted()
            if (items.isNotEmpty()) {
                args += "--playlist-items"
                args += items.joinToString(",")
            }
        }
        if (o.playlistReverse && playlistOn) args += "--playlist-reverse"

        if (o.downloadArchive) {
            args += "--download-archive"
            args += archiveFile
        }
        if (o.noOverwrites) args += "--no-overwrites"
        if (o.restrictFilenames) args += "--restrict-filenames"

        // Paths and filename template
        if (o.outputDir.isNotBlank()) {
            args += "-P"
            args += "home:${o.outputDir.trim()}"
        }
        args += "-P"
        args += "temp:$tempDir"
        var template = sanitizeTemplate(o.outputTemplate)
        if (o.playlistFolder && playlistOn) template = "%(playlist_title)s/$template"
        args += "-o"
        args += template
        args += "--trim-filenames"
        args += TRIM_FILENAMES

        // Sections and network/performance
        if (o.downloadSections.isNotBlank()) {
            args += "--download-sections"
            args += o.downloadSections.trim()
        }
        if ((o.maxFilesizeMb ?: 0) > 0) {
            args += "--max-filesize"
            args += "${o.maxFilesizeMb}M"
        }
        if ((o.concurrentFragments ?: 0) > 0) {
            args += "-N"
            args += o.concurrentFragments.toString()
        }
        if ((o.limitRateKib ?: 0) > 0) {
            args += "--limit-rate"
            args += "${o.limitRateKib}K"
        }
        args += "--retries"
        args += o.retries.coerceAtLeast(0).toString()
        if (o.proxy.isNotBlank()) {
            args += "--proxy"
            args += o.proxy.trim()
        }
        if (o.useAria2) {
            args += "--downloader"
            args += "libaria2c.so"
        }
        val cookies = o.cookiesFile?.trim()
        if (!cookies.isNullOrEmpty()) {
            args += "--cookies"
            args += cookies
        }

        // Raw user args: passed straight through as tokens, never through a shell.
        if (o.extraArgs.isNotBlank()) args += ArgTokenizer.tokenize(o.extraArgs)

        return BuiltArgs(args, displayQuality(o))
    }
}
