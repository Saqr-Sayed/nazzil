package com.saqr.nazzil.engine

enum class DownloadPhase { DOWNLOADING, PROCESSING }

data class OutputUpdate(
    val progress: Float? = null,
    val speedBytesPerSec: Long? = null,
    val etaSeconds: Long? = null,
    val sizeBytes: Long? = null,
    val playlistIndex: Int? = null,
    val playlistCount: Int? = null,
    val status: DownloadPhase? = null,
    val finalPath: String? = null,
    val isPostProcessing: Boolean = false,
)

class ParserState {
    var itemIndex: Int = 0
    var itemCount: Int = 0
    var lastPath: String? = null
    var localProgress: Float = 0f
}

object YtDlpOutputParser {
    private val ansi = Regex("""\u001B\[[0-9;]*[A-Za-z]""")
    private val itemRe = Regex("""^\[download]\s+Downloading item (\d+) of (\d+)""", RegexOption.IGNORE_CASE)
    private val progressRe = Regex("""^\[download]\s+(\d+(?:\.\d+)?)%\s+of\s+~?\s*([\d.]+)\s*([KMGTP]?i?B)\b(.*)$""", RegexOption.IGNORE_CASE)
    private val speedRe = Regex("""\bat\s+([\d.]+)\s*([KMGTP]?i?B)/s\b""", RegexOption.IGNORE_CASE)
    private val clockEtaRe = Regex("""\bETA\s+(\d{1,2}:\d{2}(?::\d{2})?)""")
    private val destinationRe = Regex("""^\[download]\s+Destination:\s*(.+)$""")
    private val alreadyRe = Regex("""^\[download]\s+(.+?)\s+has already been downloaded(?: and merged)?\s*$""")
    private val mergerRe = Regex("""^\[Merger]\s+Merging formats into\s+"(.*)"\s*$""")
    private val extractAudioRe = Regex("""^\[ExtractAudio]\s+Destination:\s*(.+)$""")
    private val moveRe = Regex("""^\[MoveFiles]\s+Moving file\s+"(.*)"\s+to\s+"(.*)"\s*$""")
    private val postRe = Regex(
        """^\[(Merger|ExtractAudio|VideoConvertor|VideoRemuxer|Fixup\w+|EmbedThumbnail|EmbedSubtitle|Metadata|ThumbnailsConvertor|SubtitlesConvertor|SplitChapters|MoveFiles|ModifyChapters|SponsorBlock|Concatenate)]""",
        RegexOption.IGNORE_CASE,
    )
    private val ariaRe = Regex("""^\[#([0-9A-Fa-f]+)\s+([\d.]+)\s*([KMGTP]?i?B)/([\d.]+)\s*([KMGTP]?i?B)\((\d+)%\)(.*)]$""", RegexOption.IGNORE_CASE)
    private val ariaDlRe = Regex("""\bDL:([\d.]+)([KMGTP]?i?B)""", RegexOption.IGNORE_CASE)
    private val ariaEtaRe = Regex("""\bETA:([0-9]+[hms][0-9hms]*)""", RegexOption.IGNORE_CASE)

    fun overallProgress(localPercent: Float, item: Int, count: Int): Float {
        val local = localPercent.coerceIn(0f, 100f)
        if (item <= 0 || count <= 0 || item > count) return local
        return (((item - 1) + local / 100f) / count * 100f).coerceIn(0f, 99f)
    }

    private fun parseUnit(unit: String): Long = when (unit.uppercase()) {
        "B" -> 1L
        "KIB" -> 1024L
        "KB" -> 1000L
        "MIB" -> 1024L * 1024L
        "MB" -> 1000L * 1000L
        "GIB" -> 1024L * 1024L * 1024L
        "GB" -> 1000L * 1000L * 1000L
        "TIB" -> 1024L * 1024L * 1024L * 1024L
        "TB" -> 1000L * 1000L * 1000L * 1000L
        "PIB" -> 1024L * 1024L * 1024L * 1024L * 1024L
        "PB" -> 1000L * 1000L * 1000L * 1000L * 1000L
        else -> 1L
    }

    private fun bytes(num: String, unit: String): Long =
        (num.toDoubleOrNull() ?: 0.0).times(parseUnit(unit).toDouble()).toLong()

    private fun parseClock(text: String): Long? {
        val parts = text.split(':').mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> null
        }
    }

    private fun parseAriaEta(text: String): Long? {
        var total = 0L
        var found = false
        for (m in Regex("""(\d+)([hms])""").findAll(text.lowercase())) {
            found = true
            val n = m.groupValues[1].toLongOrNull() ?: continue
            total += when (m.groupValues[2]) {
                "h" -> n * 3600
                "m" -> n * 60
                else -> n
            }
        }
        return if (found) total else null
    }

    private fun unquote(s: String): String = s.trim().removeSurrounding("\"").trim()

    private fun unescapeQuoted(s: String): String = s.replace("\\\"", "\"").replace("\\\\", "\\")

    private fun isPartial(path: String): Boolean = path.endsWith(".part") || path.contains(".part-Frag")

    private fun playlistFields(state: ParserState): Pair<Int?, Int?> =
        if (state.itemIndex > 0 && state.itemCount > 0) state.itemIndex to state.itemCount else null to null

    fun parse(line: String, state: ParserState = ParserState()): OutputUpdate? {
        val raw = line.replace(ansi, "").trim()
        if (raw.isEmpty()) return null

        // aria2c external downloader progress line
        ariaRe.matchEntire(raw)?.let { m ->
            val percent = m.groupValues[6].toFloatOrNull() ?: return@let
            val total = bytes(m.groupValues[4], m.groupValues[5])
            val rest = m.groupValues[7]
            val speed = ariaDlRe.find(rest)?.let { d -> bytes(d.groupValues[1], d.groupValues[2]) }
            val eta = ariaEtaRe.find(rest)?.let { e -> parseAriaEta(e.groupValues[1]) }
            state.localProgress = percent
            val (idx, count) = playlistFields(state)
            val progress = if (idx != null) overallProgress(percent, idx, count!!) else percent.coerceIn(0f, 100f)
            return OutputUpdate(
                progress = progress, speedBytesPerSec = speed, etaSeconds = eta, sizeBytes = total,
                playlistIndex = idx, playlistCount = count, status = DownloadPhase.DOWNLOADING,
            )
        }

        itemRe.find(raw)?.let { m ->
            val index = m.groupValues[1].toIntOrNull() ?: return@let
            val count = m.groupValues[2].toIntOrNull() ?: return@let
            if (index <= 0 || count <= 0 || index > count) return@let
            state.itemIndex = index
            state.itemCount = count
            state.localProgress = 0f
            return OutputUpdate(
                progress = overallProgress(0f, index, count),
                playlistIndex = index, playlistCount = count, status = DownloadPhase.DOWNLOADING,
            )
        }

        if (raw.startsWith("[download]", ignoreCase = true)) {
            progressRe.matchEntire(raw)?.let { m ->
                val percent = m.groupValues[1].toFloatOrNull() ?: return@let
                val total = bytes(m.groupValues[2], m.groupValues[3])
                val rest = m.groupValues[4]
                val speed = speedRe.find(rest)?.let { s -> bytes(s.groupValues[1], s.groupValues[2]) }
                val eta = clockEtaRe.find(rest)?.let { e -> parseClock(e.groupValues[1]) }
                state.localProgress = percent
                val (idx, count) = playlistFields(state)
                val progress = if (idx != null) overallProgress(percent, idx, count!!) else percent.coerceIn(0f, 100f)
                return OutputUpdate(
                    progress = progress, speedBytesPerSec = speed, etaSeconds = eta, sizeBytes = total,
                    playlistIndex = idx, playlistCount = count, status = DownloadPhase.DOWNLOADING,
                )
            }
            destinationRe.matchEntire(raw)?.let { m ->
                val path = unquote(m.groupValues[1])
                if (isPartial(path)) return OutputUpdate(status = DownloadPhase.DOWNLOADING)
                state.lastPath = path
                return OutputUpdate(status = DownloadPhase.DOWNLOADING, finalPath = path)
            }
            alreadyRe.matchEntire(raw)?.let { m ->
                val path = unquote(m.groupValues[1])
                if (isPartial(path)) return OutputUpdate(status = DownloadPhase.DOWNLOADING)
                state.lastPath = path
                return OutputUpdate(status = DownloadPhase.DOWNLOADING, finalPath = path)
            }
            // Everything else under [download] (retries, errors, fragment notices) is informational.
            return null
        }

        mergerRe.matchEntire(raw)?.let { m ->
            val path = unescapeQuoted(m.groupValues[1].trim())
            state.lastPath = path
            return OutputUpdate(status = DownloadPhase.PROCESSING, finalPath = path, isPostProcessing = true)
        }
        extractAudioRe.matchEntire(raw)?.let { m ->
            val path = unescapeQuoted(unquote(m.groupValues[1]))
            if (!isPartial(path)) state.lastPath = path
            return OutputUpdate(
                status = DownloadPhase.PROCESSING, finalPath = path.takeIf { !isPartial(it) }, isPostProcessing = true,
            )
        }
        moveRe.matchEntire(raw)?.let { m ->
            val newPath = unescapeQuoted(m.groupValues[2].trim())
            state.lastPath = newPath
            return OutputUpdate(status = DownloadPhase.PROCESSING, finalPath = newPath, isPostProcessing = true)
        }
        if (postRe.containsMatchIn(raw)) {
            return OutputUpdate(status = DownloadPhase.PROCESSING, isPostProcessing = true)
        }
        return null
    }
}
