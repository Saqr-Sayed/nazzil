package com.saqr.nazzil.data

/** Decides when the yt-dlp engine should auto-update to the latest stable release. */
object AutoUpdatePolicy {
    const val INTERVAL_MS = 24L * 60 * 60 * 1000

    fun shouldRun(enabled: Boolean, busy: Boolean, now: Long, lastAttemptMs: Long): Boolean {
        if (!enabled || busy) return false
        if (lastAttemptMs <= 0L) return true
        return now - lastAttemptMs >= INTERVAL_MS
    }
}
