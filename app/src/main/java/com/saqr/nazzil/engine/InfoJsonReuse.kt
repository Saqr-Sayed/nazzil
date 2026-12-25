package com.saqr.nazzil.engine

/** Decides when a single-video download can reuse the raw analysis JSON via --load-info-json. */
object InfoJsonReuse {
    const val INFO_FILE_NAME = "info.json"
    private val BLOCKED_LIVE_STATUS = setOf("is_live", "is_upcoming", "post_live")

    fun canReuse(info: MediaInfo, options: DownloadOptions): Boolean {
        if (info.is_live || info.live_status in BLOCKED_LIVE_STATUS) return false
        // Analysis does not request subtitles, so the saved JSON has no requested subtitle tracks.
        if (options.writeSubs || options.writeAutoSubs || options.embedSubs || options.convertSubs != SubConvert.NONE) return false
        if (options.playlistMode == PlaylistMode.ALL || options.playlistMode == PlaylistMode.SELECTED) return false
        return true
    }

    /** Retries with normal extraction only if the cached attempt failed before any download output started. */
    fun shouldFallback(usedInfoJson: Boolean, success: Boolean, cancelled: Boolean, transferStarted: Boolean): Boolean =
        usedInfoJson && !success && !cancelled && !transferStarted
}
