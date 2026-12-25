package com.saqr.nazzil.data

import java.io.File

object OutputFolder {
    const val DEFAULT = "Nazzil"
    private const val INVALID_CHARS = "\\:*?\"<>|"

    fun sanitize(raw: String): String {
        val trimmed = raw.trim().trim('/').trim()
        if (trimmed.isEmpty()) return DEFAULT
        val segments = trimmed.split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .map { seg ->
                seg.map { ch -> if (ch in INVALID_CHARS || ch.code < 32) '_' else ch }.joinToString("")
            }
            .filter { it.isNotEmpty() }
        return segments.joinToString("/").ifBlank { DEFAULT }
    }

    fun resolve(downloadsRoot: File, raw: String): File = File(downloadsRoot, sanitize(raw))
}
