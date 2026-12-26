package com.saqr.nazzil.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.saqr.nazzil.R
import com.saqr.nazzil.engine.AudioFormat
import com.saqr.nazzil.engine.Container
import com.saqr.nazzil.engine.DownloadOptions
import com.saqr.nazzil.engine.FormatRow
import com.saqr.nazzil.engine.PlaylistMode
import com.saqr.nazzil.engine.QualityPreset
import com.saqr.nazzil.engine.Recode
import com.saqr.nazzil.engine.SponsorMode
import kotlin.math.roundToInt

private fun isAudioMode(o: DownloadOptions): Boolean =
    o.extractAudio || o.quality == QualityPreset.AUDIO_MP3 || o.quality == QualityPreset.AUDIO_M4A

@Composable
private fun audioFormatName(o: DownloadOptions): String =
    if (o.audioFormat == AudioFormat.BEST) stringResource(R.string.analyze_audio_only_value) else o.audioFormat.displayName

@Composable
private fun audioExtractLabel(o: DownloadOptions): String {
    val quality = if (o.audioQuality <= 0) {
        stringResource(R.string.analyze_audio_quality_best)
    } else {
        stringResource(R.string.analyze_audio_quality_value, o.audioQuality.coerceIn(0, 10))
    }
    return stringResource(R.string.analyze_audio_extract_value, audioFormatName(o), quality)
}

@Composable
private fun extrasSuffix(o: DownloadOptions, includeContainer: Boolean): String {
    val parts = mutableListOf<String>()
    if (includeContainer && o.container != Container.AUTO) parts += o.container.ytName!!.uppercase()
    if (o.recode != Recode.NONE) parts += stringResource(R.string.analyze_quality_recode, o.recode.ytName!!.uppercase())
    return if (parts.isEmpty()) "" else " · " + parts.joinToString(" · ")
}

/** The quality that "Auto" in the format sheet resolves to. */
@Composable
fun autoQualityLabel(o: DownloadOptions): String {
    if (isAudioMode(o)) return audioExtractLabel(o)
    return stringResource(R.string.analyze_quality_best_format) + extrasSuffix(o, includeContainer = true)
}

/** Human label of the quality preset (ignoring any manually selected format). */
@Composable
fun presetQualityLabel(o: DownloadOptions): String {
    if (isAudioMode(o)) return audioExtractLabel(o)
    val base = when (o.quality) {
        QualityPreset.BEST -> stringResource(R.string.analyze_quality_best_format)
        QualityPreset.P1080 -> "1080p"
        QualityPreset.P720 -> "720p"
        QualityPreset.P480 -> "480p"
        QualityPreset.AUDIO_MP3 -> "MP3"
        QualityPreset.AUDIO_M4A -> "M4A"
        QualityPreset.CUSTOM -> stringResource(R.string.analyze_quality_best_format)
    }
    return base + extrasSuffix(o, includeContainer = true)
}

/** What the current draft will actually ask yt-dlp for. */
@Composable
fun qualityLabel(o: DownloadOptions, rows: List<FormatRow>): String {
    if (isAudioMode(o)) return audioExtractLabel(o)
    if (o.customFormatExpr.isNotBlank()) return stringResource(R.string.analyze_quality_custom_expr)
    if (o.quality == QualityPreset.CUSTOM) {
        val row = o.selectedFormatId?.let { id -> rows.firstOrNull { it.formatId == id } }
        if (row != null) {
            val resolution = if (row.isAudioOnly) stringResource(R.string.analyze_audio_only_value) else row.resolutionLabel
            var text = resolution
            if (row.ext.isNotBlank()) text += " · ${row.ext.uppercase()}"
            if (!row.isAudioOnly && (row.fps ?: 0.0) >= 48.0) {
                text += " · " + stringResource(R.string.format_fps, row.fps!!.roundToInt())
            }
            return text + extrasSuffix(o, includeContainer = !row.isAudioOnly)
        }
        val id = o.selectedFormatId?.takeIf { it.isNotBlank() }
            ?: return stringResource(R.string.analyze_quality_best_format) + extrasSuffix(o, true)
        return stringResource(R.string.analyze_quality_custom_id, id) + extrasSuffix(o, true)
    }
    return presetQualityLabel(o)
}

/** One-line summary of non-default advanced options for the analyze screen. */
@Composable
fun optionsSummary(o: DownloadOptions): String {
    val parts = mutableListOf<String>()
    if (!isAudioMode(o)) {
        if (o.container != Container.AUTO) parts += o.container.ytName!!.uppercase()
        if (o.recode != Recode.NONE) {
            parts += stringResource(R.string.analyze_options_summary_recode, o.recode.ytName!!.uppercase())
        }
    }
    if (isAudioMode(o)) parts += stringResource(R.string.analyze_options_summary_audio, audioFormatName(o))
    if (o.writeSubs || o.writeAutoSubs || o.embedSubs) {
        parts += stringResource(
            if (o.embedSubs) R.string.analyze_options_summary_subs_embedded else R.string.analyze_options_summary_subs,
        )
    }
    if (o.writeThumbnail || o.embedThumbnail) parts += stringResource(R.string.analyze_options_summary_thumbnail)
    if (o.embedMetadata || o.writeInfoJson) parts += stringResource(R.string.analyze_options_summary_metadata)
    if (o.embedChapters || o.splitChapters) parts += stringResource(R.string.analyze_options_summary_chapters)
    if (o.sponsorMode != SponsorMode.OFF) parts += stringResource(R.string.analyze_options_summary_sponsor)
    val playlistOn = o.playlistMode == PlaylistMode.ALL || o.playlistMode == PlaylistMode.SELECTED
    if (playlistOn && o.playlistFolder) parts += stringResource(R.string.analyze_options_summary_playlist_folder)
    if (playlistOn && o.playlistReverse) parts += stringResource(R.string.analyze_options_summary_playlist_reverse)
    if (o.downloadArchive) parts += stringResource(R.string.analyze_options_summary_archive)
    if (!o.noOverwrites) parts += stringResource(R.string.analyze_options_summary_overwrite)
    if (o.restrictFilenames) parts += stringResource(R.string.analyze_options_summary_restrict)
    if (o.downloadSections.isNotBlank()) parts += stringResource(R.string.analyze_options_summary_sections)
    if ((o.maxFilesizeMb ?: 0) > 0) parts += stringResource(R.string.analyze_options_summary_maxsize)
    if ((o.limitRateKib ?: 0) > 0) parts += stringResource(R.string.analyze_options_summary_rate)
    if (o.proxy.isNotBlank()) parts += stringResource(R.string.analyze_options_summary_proxy)
    if (o.useAria2) parts += stringResource(R.string.analyze_options_summary_aria2)
    if (!o.cookiesFile.isNullOrBlank()) parts += stringResource(R.string.analyze_options_summary_cookies)
    if (o.extraArgs.isNotBlank()) parts += stringResource(R.string.analyze_options_summary_extra)
    return if (parts.isEmpty()) {
        stringResource(R.string.analyze_options_default_summary)
    } else {
        parts.joinToString(" · ")
    }
}
