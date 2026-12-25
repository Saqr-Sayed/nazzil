package com.saqr.nazzil.engine

/** Analysis tuning: try a single lightweight YouTube client first, then fall back to yt-dlp defaults. */
object AnalyzeTuning {
    const val YOUTUBE_EXTRACTOR_ARGS = "youtube:player_client=visionos"

    private val NO_RETRY_CODES = setOf(ErrorCode.CANCELLED, ErrorCode.TIMEOUT, ErrorCode.ENGINE_INIT)

    fun shouldRetryDefault(info: MediaInfo?, error: AnalysisException?): Boolean {
        if (error != null) return error.code !in NO_RETRY_CODES
        if (info == null) return true
        return info.formats.isEmpty() && info.entries.isEmpty()
    }
}
