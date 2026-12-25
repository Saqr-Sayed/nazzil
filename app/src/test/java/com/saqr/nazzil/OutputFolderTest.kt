package com.saqr.nazzil

import com.saqr.nazzil.data.OutputFolder
import org.junit.Assert.assertEquals
import org.junit.Test

class OutputFolderTest {
    @Test
    fun defaultsWhenBlank() {
        assertEquals("Nazzil", OutputFolder.sanitize(""))
        assertEquals("Nazzil", OutputFolder.sanitize("   "))
        assertEquals("Nazzil", OutputFolder.sanitize("///"))
    }

    @Test
    fun trimsSlashesAndEmptySegments() {
        assertEquals("Nazzil/Video", OutputFolder.sanitize("  /Nazzil//Video/  "))
        assertEquals("Nazzil/Audio", OutputFolder.sanitize("Nazzil/./Audio"))
    }

    @Test
    fun stripsParentTraversalSegments() {
        assertEquals("evil", OutputFolder.sanitize("../evil"))
        assertEquals("Nazzil/x", OutputFolder.sanitize("Nazzil/../x"))
        assertEquals("Nazzil", OutputFolder.sanitize(".."))
        assertEquals("Nazzil", OutputFolder.sanitize("../.."))
    }

    @Test
    fun replacesUnsafeCharacters() {
        assertEquals("bad_name_", OutputFolder.sanitize("bad:name?"))
        assertEquals("a_b", OutputFolder.sanitize("a\\b"))
        assertEquals("Nazzil/My_Videos", OutputFolder.sanitize("Nazzil/My_Videos"))
    }

    @Test
    fun keepsArabicFolderNames() {
        assertEquals("نزّل/صوتيات", OutputFolder.sanitize("نزّل/صوتيات"))
    }
}
