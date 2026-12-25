package com.saqr.nazzil.engine

/** Filename template fields that the block editor can build and recognise. */
enum class TemplateField(val key: String, val token: String) {
    TITLE("title", "%(title)s"),
    ID("id", "%(id)s"),
    UPLOADER("uploader", "%(uploader)s"),
    UPLOAD_DATE("upload_date", "%(upload_date)s"),
    DURATION("duration", "%(duration_string)s"),
    RESOLUTION("resolution", "%(resolution)s"),
    PLAYLIST_INDEX("playlist_index", "%(playlist_index)s"),
    EXT("ext", "%(ext)s"),
}

/**
 * Helpers for the filename template block editor. Templates are built from a list of
 * [TemplateField]s joined by " - ", with the extension always fixed at the end.
 */
object OutputTemplate {
    const val DEFAULT = "%(title)s.%(ext)s"
    const val LEGACY_DEFAULT = "%(title)s [%(id)s].%(ext)s"

    private val tokenRegex = Regex("""%\(([a-zA-Z0-9_]+)\)s""")
    private val allowedLiteral = Regex("""^[\s\-_.,\[\]()|]*$""")

    fun migrate(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty() || cleaned == LEGACY_DEFAULT) return DEFAULT
        return cleaned
    }

    /** Ensures the extension is present once and last. */
    fun normalize(fields: List<TemplateField>): List<TemplateField> =
        fields.filter { it != TemplateField.EXT }.distinct() + TemplateField.EXT

    fun build(fields: List<TemplateField>): String {
        val ordered = normalize(fields)
        val body = ordered.filter { it != TemplateField.EXT }.joinToString(" - ") { it.token }
        return if (body.isEmpty()) TemplateField.EXT.token else "$body.${TemplateField.EXT.token}"
    }

    /**
     * Parses a template into ordered fields, or null when it contains unknown tokens or
     * text that the block editor would lose (such as custom separators or folders).
     */
    fun parse(raw: String): List<TemplateField>? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val fields = mutableListOf<TemplateField>()
        var index = 0
        for (match in tokenRegex.findAll(cleaned)) {
            if (!allowedLiteral.matches(cleaned.substring(index, match.range.first))) return null
            val field = TemplateField.entries.firstOrNull { it.key.equals(match.groupValues[1], ignoreCase = true) }
                ?: return null
            if (field == TemplateField.EXT && match.range.last != cleaned.lastIndex) return null
            if (field in fields) return null
            fields += field
            index = match.range.last + 1
        }
        if (!allowedLiteral.matches(cleaned.substring(index))) return null
        if (fields.isEmpty()) return null
        return normalize(fields)
    }
}
