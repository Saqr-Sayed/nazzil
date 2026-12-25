package com.saqr.nazzil.engine

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EngineRollbackTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun binary(): File = File(tmp.newFolder("yt-dlp"), "yt-dlp").apply { writeText("new") }

    @Test
    fun missingBackupNeverDeletesWorkingBinary() {
        val binary = binary()
        val backup = File(tmp.root, "missing-backup")
        val restored = EngineRollback.restore(backup, binary, backedUp = false, hadBinary = true) {
            throw AssertionError("reinit must not run when a binary existed")
        }
        assertFalse(restored)
        assertTrue(binary.isFile)
        assertEquals("new", binary.readText())
    }

    @Test
    fun verifiedBackupReplacesUpdatedBinary() {
        val binary = binary()
        val backup = File(tmp.root, "yt-dlp-backup").apply { writeText("old") }
        val restored = EngineRollback.restore(backup, binary, backedUp = true, hadBinary = true) {
            throw AssertionError("reinit must not run when a backup exists")
        }
        assertTrue(restored)
        assertEquals("old", binary.readText())
        assertTrue(binary.canExecute())
    }

    @Test
    fun missingInitialBinaryIsRecreatedFromBundle() {
        val binary = File(File(tmp.root, "yt-dlp"), "yt-dlp")
        val restored = EngineRollback.restore(File(tmp.root, "none"), binary, backedUp = false, hadBinary = false) { dir ->
            File(dir, "yt-dlp").writeText("bundled")
        }
        assertTrue(restored)
        assertEquals("bundled", binary.readText())
    }

    @Test
    fun failedReinitReportsFailure() {
        val binary = File(File(tmp.root, "yt-dlp"), "yt-dlp")
        val restored = EngineRollback.restore(File(tmp.root, "none"), binary, backedUp = false, hadBinary = false) {
            throw IllegalStateException("bundle unreadable")
        }
        assertFalse(restored)
    }
}
