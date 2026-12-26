package com.saqr.nazzil.engine

import kotlin.math.roundToInt

/** Standard quality uses the shorter side, so portrait videos read 1080p instead of 1920p. */
private fun videoResolution(width: Int?, height: Int?): Int? =
    if (width != null && height != null && width > 0 && height > 0) minOf(width, height) else height?.takeIf { it > 0 }

data class FormatRow(
    val formatId: String,
    val ext: String,
    val height: Int?,
    val fps: Double?,
    val abr: Double?,
    val videoCodec: String?,
    val audioCodec: String?,
    val sizeBytes: Long?,
    val hasVideo: Boolean,
    val hasAudio: Boolean,
    val videoOnly: Boolean,
    val isAudioOnly: Boolean,
) {
    val resolutionLabel: String
        get() = when {
            isAudioOnly -> "Audio"
            height != null -> "${height}p" + if ((fps ?: 0.0) >= 48.0) "60" else ""
            else -> "Video"
        }

    val codecLabel: String?
        get() = listOfNotNull(videoCodec, audioCodec).joinToString(" + ").ifEmpty { null }
}

object FormatCatalog {
    private const val MAX_VIDEO_ROWS = 20
    private const val MAX_AUDIO_ROWS = 12

    fun hasVideo(f: FormatInfo): Boolean {
        val v = f.vcodec?.trim()?.lowercase()
        return !v.isNullOrEmpty() && v != "none"
    }

    fun hasAudio(f: FormatInfo): Boolean {
        val a = f.acodec?.trim()?.lowercase()
        return !a.isNullOrEmpty() && a != "none"
    }

    private fun isStoryboard(f: FormatInfo): Boolean {
        val note = f.format_note?.lowercase().orEmpty()
        return f.protocol.equals("mhtml", true) || f.ext.equals("mhtml", true) ||
            note.contains("storyboard") || note.contains("thumbnails")
    }

    private fun fpsBucket(fps: Double?): Int = if ((fps ?: 0.0) >= 48.0) 1 else 0

    fun codecName(codec: String?): String? {
        val c = codec?.trim()?.lowercase()
        if (c.isNullOrEmpty() || c == "none") return null
        return when {
            c.startsWith("avc1") || c.startsWith("h264") -> "H.264"
            c.startsWith("hev1") || c.startsWith("hvc1") || c.startsWith("hevc") -> "HEVC"
            c.startsWith("vp09") || c.startsWith("vp9") -> "VP9"
            c.startsWith("vp8") || c.startsWith("vp08") -> "VP8"
            c.startsWith("av01") || c.startsWith("av1") -> "AV1"
            c.startsWith("mp4a") -> "AAC"
            c.startsWith("opus") -> "Opus"
            c.startsWith("vorbis") -> "Vorbis"
            c.startsWith("mp3") -> "MP3"
            c.startsWith("flac") -> "FLAC"
            c.startsWith("ec-3") -> "E-AC-3"
            c.startsWith("ac-3") -> "AC-3"
            else -> c.substringBefore('.').uppercase()
        }
    }

    private fun toRow(f: FormatInfo): FormatRow? {
        val id = f.format_id?.takeIf { it.isNotBlank() } ?: return null
        val v = hasVideo(f)
        val a = hasAudio(f)
        val size = f.filesize?.takeIf { it > 0 } ?: f.filesize_approx?.takeIf { it > 0 }
        return FormatRow(
            formatId = id,
            ext = f.ext.orEmpty(),
            height = videoResolution(f.width, f.height),
            fps = f.fps,
            abr = f.abr,
            videoCodec = if (v) codecName(f.vcodec) else null,
            audioCodec = if (a) codecName(f.acodec) else null,
            sizeBytes = size,
            hasVideo = v,
            hasAudio = a,
            videoOnly = v && !a,
            isAudioOnly = !v && a,
        )
    }

    fun buildRows(formats: List<FormatInfo>): List<FormatRow> {
        val usable = formats.filter { (hasVideo(it) || hasAudio(it)) && !isStoryboard(it) }

        val videoRows = usable.filter { hasVideo(it) }
            .sortedWith(
                compareByDescending<FormatInfo> { videoResolution(it.width, it.height) ?: 0 }
                    .thenByDescending { fpsBucket(it.fps) }
                    .thenByDescending { hasAudio(it) }
                    .thenByDescending { it.tbr ?: 0.0 }
            )
            .distinctBy { listOf(videoResolution(it.width, it.height) ?: 0, fpsBucket(it.fps), it.ext.orEmpty().lowercase(), codecName(it.vcodec).orEmpty()) }
            .mapNotNull { toRow(it) }
            .take(MAX_VIDEO_ROWS)

        val audioRows = usable.filter { !hasVideo(it) && hasAudio(it) }
            .sortedByDescending { ((it.abr ?: 0.0) / 32.0).roundToInt() }
            .distinctBy { listOf(it.ext.orEmpty().lowercase(), ((it.abr ?: 0.0) / 32.0).roundToInt()) }
            .mapNotNull { toRow(it) }
            .take(MAX_AUDIO_ROWS)

        return videoRows + audioRows
    }

    fun selectorForFormat(row: FormatRow): String =
        if (row.videoOnly) "${row.formatId}+bestaudio/best" else row.formatId

    fun presetSelector(preset: QualityPreset): String? = when (preset) {
        // Resolution presets sort by yt-dlp's `res` field (shorter video side) instead of filtering by
        // height, so portrait videos pick 1080x1920 for 1080p instead of 608x1080.
        QualityPreset.BEST, QualityPreset.P1080, QualityPreset.P720, QualityPreset.P480 -> "bestvideo*+bestaudio/best"
        QualityPreset.AUDIO_MP3, QualityPreset.AUDIO_M4A -> "bestaudio/best"
        QualityPreset.CUSTOM -> null
    }

    /** Target for yt-dlp's `res` sort field (shorter video side), matching the UI resolution label. */
    fun resolutionPreference(preset: QualityPreset): Int? = when (preset) {
        QualityPreset.P1080 -> 1080
        QualityPreset.P720 -> 720
        QualityPreset.P480 -> 480
        else -> null
    }
}
