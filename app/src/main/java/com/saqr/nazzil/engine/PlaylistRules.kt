package com.saqr.nazzil.engine

/** Decides which playlist download modes make sense for an analyzed link. */
object PlaylistRules {
    /** A flat playlist result has `_type == "playlist"` or entries but no formats of its own. */
    fun isPlaylistResponse(info: MediaInfo): Boolean =
        info.type == "playlist" || (info.entries.isNotEmpty() && info.formats.isEmpty())

    fun allowedModes(isPlaylist: Boolean, watchAndList: Boolean): List<PlaylistMode> = when {
        !isPlaylist -> listOf(PlaylistMode.NONE)
        watchAndList -> listOf(PlaylistMode.ALL, PlaylistMode.CURRENT, PlaylistMode.SELECTED)
        else -> listOf(PlaylistMode.ALL, PlaylistMode.SELECTED)
    }

    fun defaultMode(isPlaylist: Boolean, watchAndList: Boolean): PlaylistMode = when {
        !isPlaylist -> PlaylistMode.NONE
        watchAndList -> PlaylistMode.CURRENT
        else -> PlaylistMode.ALL
    }
}
