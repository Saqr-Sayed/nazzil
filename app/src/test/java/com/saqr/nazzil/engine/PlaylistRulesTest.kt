package com.saqr.nazzil.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistRulesTest {
    private fun video(entries: List<PlaylistEntry> = emptyList(), formats: List<FormatInfo> = emptyList()) =
        MediaInfo(type = "video", id = "v1", title = "Video", entries = entries, formats = formats)

    @Test
    fun singleVideoAllowsNoPlaylistMode() {
        assertEquals(listOf(PlaylistMode.NONE), PlaylistRules.allowedModes(isPlaylist = false, watchAndList = false))
        assertEquals(PlaylistMode.NONE, PlaylistRules.defaultMode(isPlaylist = false, watchAndList = false))
    }

    @Test
    fun purePlaylistAllowsAllAndSelectedOnly() {
        assertEquals(
            listOf(PlaylistMode.ALL, PlaylistMode.SELECTED),
            PlaylistRules.allowedModes(isPlaylist = true, watchAndList = false),
        )
        assertEquals(PlaylistMode.ALL, PlaylistRules.defaultMode(isPlaylist = true, watchAndList = false))
    }

    @Test
    fun watchAndListAllowsCurrentAndDefaultsToIt() {
        assertEquals(
            listOf(PlaylistMode.ALL, PlaylistMode.CURRENT, PlaylistMode.SELECTED),
            PlaylistRules.allowedModes(isPlaylist = true, watchAndList = true),
        )
        assertEquals(PlaylistMode.CURRENT, PlaylistRules.defaultMode(isPlaylist = true, watchAndList = true))
    }

    @Test
    fun playlistResponseDetectsTypedPlaylistEvenWithoutEntries() {
        assertTrue(PlaylistRules.isPlaylistResponse(MediaInfo(type = "playlist", id = "p1", title = "Empty")))
        assertFalse(PlaylistRules.isPlaylistResponse(video()))
    }

    @Test
    fun playlistResponseDetectsFlatEntriesWithoutFormats() {
        val entry = PlaylistEntry(id = "e1", title = "One")
        assertTrue(PlaylistRules.isPlaylistResponse(video(entries = listOf(entry))))
        assertFalse(
            PlaylistRules.isPlaylistResponse(
                video(entries = listOf(entry), formats = listOf(FormatInfo(format_id = "18"))),
            ),
        )
    }
}
