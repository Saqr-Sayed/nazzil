package com.saqr.nazzil.engine

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ThumbnailInfo(
    val url: String = "",
    val width: Int? = null,
    val height: Int? = null,
)

@Serializable
data class FormatInfo(
    val format_id: String? = null,
    val ext: String? = null,
    val vcodec: String? = null,
    val acodec: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val fps: Double? = null,
    val filesize: Long? = null,
    val filesize_approx: Long? = null,
    val tbr: Double? = null,
    val abr: Double? = null,
    val vbr: Double? = null,
    val format_note: String? = null,
    val protocol: String? = null,
    val resolution: String? = null,
)

@Serializable
data class PlaylistEntry(
    val id: String? = null,
    val title: String? = null,
    val url: String? = null,
    val duration: Double? = null,
    val uploader: String? = null,
    val thumbnails: List<ThumbnailInfo> = emptyList(),
    @SerialName("ie_key") val ieKey: String? = null,
)

@Serializable
data class MediaInfo(
    @SerialName("_type") val type: String? = null,
    val id: String? = null,
    val title: String? = null,
    val fulltitle: String? = null,
    val uploader: String? = null,
    val channel: String? = null,
    val duration: Double? = null,
    val thumbnail: String? = null,
    val thumbnails: List<ThumbnailInfo> = emptyList(),
    val view_count: Long? = null,
    val like_count: Long? = null,
    val upload_date: String? = null,
    val webpage_url: String? = null,
    val extractor_key: String? = null,
    val is_live: Boolean = false,
    val live_status: String? = null,
    val description: String? = null,
    val formats: List<FormatInfo> = emptyList(),
    val entries: List<PlaylistEntry> = emptyList(),
    val playlist_count: Int? = null,
)

enum class QualityPreset { BEST, P1080, P720, P480, AUDIO_MP3, AUDIO_M4A, CUSTOM }

enum class Container(val ytName: String?) { AUTO(null), MP4("mp4"), MKV("mkv"), WEBM("webm") }

enum class Recode(val ytName: String?) { NONE(null), MP4("mp4"), MKV("mkv"), WEBM("webm") }

enum class AudioFormat(val ytName: String) {
    MP3("mp3"), M4A("m4a"), OPUS("opus"), FLAC("flac"), WAV("wav"), BEST("best");

    val displayName: String get() = if (this == BEST) "Audio" else name
}

enum class SubConvert(val ytName: String?) { NONE(null), SRT("srt"), VTT("vtt"), ASS("ass"), LRC("lrc") }

enum class SponsorMode { OFF, MARK, REMOVE }

enum class PlaylistMode { NONE, ALL, CURRENT, SELECTED }

@Serializable
data class DownloadOptions(
    val quality: QualityPreset = QualityPreset.BEST,
    val selectedFormatId: String? = null,
    val selectedFormatVideoOnly: Boolean = false,
    val customFormatExpr: String = "",
    val container: Container = Container.MP4,
    val recode: Recode = Recode.NONE,
    val extractAudio: Boolean = false,
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val audioQuality: Int = 0,
    val writeSubs: Boolean = false,
    val writeAutoSubs: Boolean = false,
    val subLangs: String = "ar,en",
    val embedSubs: Boolean = false,
    val convertSubs: SubConvert = SubConvert.NONE,
    val writeThumbnail: Boolean = false,
    val embedThumbnail: Boolean = true,
    val writeInfoJson: Boolean = false,
    val embedMetadata: Boolean = true,
    val embedChapters: Boolean = true,
    val splitChapters: Boolean = false,
    val sponsorMode: SponsorMode = SponsorMode.OFF,
    val sponsorCategories: List<String> = listOf("sponsor", "selfpromo", "interaction"),
    val playlistMode: PlaylistMode = PlaylistMode.NONE,
    val playlistItems: List<Int> = emptyList(),
    val playlistFolder: Boolean = false,
    val playlistReverse: Boolean = false,
    val downloadArchive: Boolean = false,
    val noOverwrites: Boolean = true,
    val restrictFilenames: Boolean = false,
    val outputTemplate: String = DEFAULT_TEMPLATE,
    val downloadSections: String = "",
    val maxFilesizeMb: Int? = null,
    val concurrentFragments: Int? = null,
    val limitRateKib: Int? = null,
    val retries: Int = 10,
    val proxy: String = "",
    val extraArgs: String = "",
    val cookiesFile: String? = null,
    /** Temporary analysis JSON used with --load-info-json for single-video tasks. */
    val infoJsonFile: String? = null,
    val outputDir: String = "",
) {
    companion object {
        const val DEFAULT_TEMPLATE = OutputTemplate.DEFAULT
    }
}

/** True when the user wants an audio-only result. */
val DownloadOptions.audioMode: Boolean
    get() = extractAudio || quality == QualityPreset.AUDIO_MP3 || quality == QualityPreset.AUDIO_M4A
