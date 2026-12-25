package com.saqr.nazzil

import com.saqr.nazzil.engine.DownloadOptions
import com.saqr.nazzil.engine.OutputTemplate
import com.saqr.nazzil.engine.TemplateField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputTemplateTest {
    @Test
    fun defaultTemplateIsTitleAndExtension() {
        assertEquals("%(title)s.%(ext)s", OutputTemplate.DEFAULT)
        assertEquals("%(title)s.%(ext)s", OutputTemplate.build(listOf(TemplateField.TITLE)))
        assertEquals("%(title)s.%(ext)s", DownloadOptions().outputTemplate)
    }

    @Test
    fun buildJoinsFieldsAndKeepsExtensionLast() {
        val fields = listOf(
            TemplateField.TITLE,
            TemplateField.UPLOADER,
            TemplateField.EXT,
            TemplateField.ID,
        )
        assertEquals("%(title)s - %(uploader)s - %(id)s.%(ext)s", OutputTemplate.build(fields))
        assertEquals("%(ext)s", OutputTemplate.build(listOf(TemplateField.EXT)))
        assertEquals("%(title)s.%(ext)s", OutputTemplate.build(listOf(TemplateField.TITLE, TemplateField.TITLE)))
    }

    @Test
    fun parseRecognizesBlocksAndLegacyBrackets() {
        assertEquals(listOf(TemplateField.TITLE, TemplateField.EXT), OutputTemplate.parse("%(title)s.%(ext)s"))
        assertEquals(
            listOf(TemplateField.TITLE, TemplateField.ID, TemplateField.EXT),
            OutputTemplate.parse("%(title)s [%(id)s].%(ext)s"),
        )
        assertEquals(listOf(TemplateField.EXT), OutputTemplate.parse("%(ext)s"))
        assertEquals(
            listOf(TemplateField.TITLE, TemplateField.UPLOAD_DATE, TemplateField.EXT),
            OutputTemplate.parse("%(title)s - %(upload_date)s.%(ext)s"),
        )
    }

    @Test
    fun parseRejectsTemplatesBlocksWouldLose() {
        assertNull(OutputTemplate.parse(""))
        assertNull(OutputTemplate.parse("%(unknown)s.%(ext)s"))
        assertNull(OutputTemplate.parse("%(title)s/%(id)s.%(ext)s"))
        assertNull(OutputTemplate.parse("%(title)s_%(ext)s_%(id)s"))
        assertNull(OutputTemplate.parse("fixed-name.%(ext)s"))
        assertNull(OutputTemplate.parse("%(title)s - %(title)s.%(ext)s"))
        assertNull(OutputTemplate.parse("%(ext)s.%(title)s"))
    }

    @Test
    fun migrateReplacesLegacyDefaultOnly() {
        assertEquals(OutputTemplate.DEFAULT, OutputTemplate.migrate(null))
        assertEquals(OutputTemplate.DEFAULT, OutputTemplate.migrate("  "))
        assertEquals(OutputTemplate.DEFAULT, OutputTemplate.migrate(OutputTemplate.LEGACY_DEFAULT))
        assertEquals(
            "%(title)s - %(uploader)s.%(ext)s",
            OutputTemplate.migrate("%(title)s - %(uploader)s.%(ext)s"),
        )
    }

    @Test
    fun defaultsEmbedMetadataAndChapters() {
        val options = DownloadOptions()
        assertTrue(options.embedThumbnail)
        assertTrue(options.embedMetadata)
        assertTrue(options.embedChapters)
        assertTrue(options.noOverwrites)
        assertFalse(options.writeThumbnail)
        assertFalse(options.writeInfoJson)
        assertFalse(options.splitChapters)
    }
}
