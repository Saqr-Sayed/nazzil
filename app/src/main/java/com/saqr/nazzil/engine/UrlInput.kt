package com.saqr.nazzil.engine

import java.net.URI

object UrlInput {
    data class Parsed(
        val url: String,
        val hasVideoParam: Boolean,
        val hasListParam: Boolean,
    )

    private val urlRegex = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val trailingJunk = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '>', '»', '"', '\'')

    fun parse(input: String): Result<Parsed> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("empty input"))
        // A leading dash would be parsed by yt-dlp as an option; refuse it outright.
        if (trimmed.startsWith("-")) return Result.failure(IllegalArgumentException("option-like input"))

        val match = urlRegex.find(trimmed) ?: return Result.failure(IllegalArgumentException("no http(s) url found"))
        val candidate = match.value.trimEnd(*trailingJunk)
        if (candidate.startsWith("-")) return Result.failure(IllegalArgumentException("option-like url"))

        val uri = try {
            URI(candidate)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("malformed url", e))
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return Result.failure(IllegalArgumentException("unsupported scheme"))
        val host = uri.host
        if (host.isNullOrBlank() || !host.contains('.')) return Result.failure(IllegalArgumentException("invalid host"))
        if (candidate.any { it.isWhitespace() }) return Result.failure(IllegalArgumentException("url contains whitespace"))

        val queryKeys = uri.rawQuery.orEmpty()
            .split('&')
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null else part.substring(0, idx) to part.substring(idx + 1)
            }
            .toMap()
        val hasVideo = !queryKeys["v"].isNullOrBlank()
        val hasList = !queryKeys["list"].isNullOrBlank()

        return Result.success(Parsed(candidate, hasVideo, hasList))
    }
}
