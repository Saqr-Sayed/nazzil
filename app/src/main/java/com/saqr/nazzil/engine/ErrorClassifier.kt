package com.saqr.nazzil.engine

enum class ErrorCode {
    INVALID_URL, UNSUPPORTED_URL, VIDEO_UNAVAILABLE, PRIVATE_VIDEO, LOGIN_REQUIRED, GEO_BLOCKED,
    FORMAT_UNAVAILABLE, STORAGE_FULL, STORAGE_PERMISSION, NETWORK, TIMEOUT, FFMPEG_ERROR,
    PROCESS_FAILED, ENGINE_INIT, CANCELLED, UNKNOWN,
}

object ErrorClassifier {
    private fun regex(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    private val cancel = regex("""\bcancell?ed\b""")
    private val unsupported = regex("""unsupported url""")
    private val privateVideo = regex("""private video""")
    private val geo = regex("""not available in your country|not available from your location|geo.?restrict|blocked it in your country""")
    private val format = regex("""requested format is not available|no video formats found|format is not available|formats? not available""")
    private val login = regex("""sign in|login required|log in to|--cookies|confirm you're not a bot|confirm you are not a bot|age.?restricted|this video may be inappropriate""")
    private val unavailable = regex("""video unavailable|is unavailable|has been removed|does not exist|no longer available|content isn't available|content is not available""")
    private val storageFull = regex("""no space left|enospc|disk quota exceeded""")
    private val storagePermission = regex("""permission denied|eacces|operation not permitted""")
    private val timeout = regex("""timed out|timeout""")
    private val network = regex("""unable to download webpage|name or service not known|temporary failure in name resolution|network is unreachable|connection refused|connection reset|connection aborted|http error \d{3}|failed to resolve|urlopen error""")
    private val ffmpeg = regex("""ffmpeg|ffprobe""")

    fun classify(detail: String): ErrorCode {
        if (detail.isBlank()) return ErrorCode.UNKNOWN
        return when {
            cancel.containsMatchIn(detail) -> ErrorCode.CANCELLED
            unsupported.containsMatchIn(detail) -> ErrorCode.UNSUPPORTED_URL
            privateVideo.containsMatchIn(detail) -> ErrorCode.PRIVATE_VIDEO
            geo.containsMatchIn(detail) -> ErrorCode.GEO_BLOCKED
            format.containsMatchIn(detail) -> ErrorCode.FORMAT_UNAVAILABLE
            login.containsMatchIn(detail) -> ErrorCode.LOGIN_REQUIRED
            unavailable.containsMatchIn(detail) -> ErrorCode.VIDEO_UNAVAILABLE
            storageFull.containsMatchIn(detail) -> ErrorCode.STORAGE_FULL
            storagePermission.containsMatchIn(detail) -> ErrorCode.STORAGE_PERMISSION
            timeout.containsMatchIn(detail) -> ErrorCode.TIMEOUT
            network.containsMatchIn(detail) -> ErrorCode.NETWORK
            ffmpeg.containsMatchIn(detail) -> ErrorCode.FFMPEG_ERROR
            else -> ErrorCode.PROCESS_FAILED
        }
    }
}
