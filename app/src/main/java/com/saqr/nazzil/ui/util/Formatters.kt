package com.saqr.nazzil.ui.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Latin-digit, locale-independent formatting for sizes, speeds, durations and counts. */

fun formatDuration(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "0:00"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}

fun formatDuration(seconds: Double?): String =
    if (seconds == null || seconds <= 0.0) "0:00" else formatDuration(seconds.roundToLong())

fun formatEta(seconds: Long?): String =
    if (seconds == null || seconds < 0L) "" else formatDuration(seconds)

fun formatBytes(bytes: Long?): String {
    if (bytes == null || bytes < 0L) return ""
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return String.format(Locale.US, "%.1f %s", value, units[unit])
}

fun formatSpeed(bytesPerSec: Long?): String {
    if (bytesPerSec == null || bytesPerSec <= 0L) return ""
    return "${formatBytes(bytesPerSec)}/s"
}

fun formatViews(count: Long?): String {
    if (count == null) return ""
    if (count <= 0L) return "0"
    val value = count.toDouble()
    return when {
        count < 1_000L -> count.toString()
        count < 1_000_000L -> compact(value / 1_000.0) + "K"
        count < 1_000_000_000L -> compact(value / 1_000_000.0) + "M"
        else -> compact(value / 1_000_000_000.0) + "B"
    }
}

private fun compact(value: Double): String =
    String.format(Locale.US, "%.1f", value).removeSuffix(".0")

/** yt-dlp upload_date is YYYYMMDD; anything else stays hidden. */
fun formatUploadDate(raw: String?): String? {
    if (raw == null || raw.length != 8 || raw.any { !it.isDigit() }) return null
    return "${raw.substring(0, 4)}-${raw.substring(4, 6)}-${raw.substring(6, 8)}"
}

/** Percentage text with Latin digits for the progress rows. */
fun formatPercent(progress: Float): String =
    String.format(Locale.US, "%d%%", abs(progress).coerceIn(0f, 100f).toInt())

/** Wraps a Latin/numeric value in LRI/PDI isolates so it keeps its internal order inside RTL text. */
fun ltrIsolated(value: String): String = if (value.isEmpty()) value else "\u2066$value\u2069"
