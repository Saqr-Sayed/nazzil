package com.saqr.nazzil.downloads

import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileActionsTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun task(path: String?, isPlaylist: Boolean = false) = DownloadTask(
        id = "t",
        url = "https://example.com/v",
        status = TaskStatus.COMPLETED,
        isPlaylist = isPlaylist,
        outputPath = path,
    )

    @Test
    fun isInsideAcceptsFileUnderRoot() {
        val root = File(temp.root, "Download")
        val file = File(root, "Nazzil/video.mp4")
        assertTrue(FileActions.isInside(file, root))
    }

    @Test
    fun isInsideRejectsRootItself() {
        val root = File(temp.root, "Download")
        assertFalse(FileActions.isInside(root, root))
    }

    @Test
    fun isInsideRejectsSiblingWithSharedPrefix() {
        val root = File(temp.root, "Download/Nazzil")
        val sibling = File(temp.root, "Download/NazzilOther/video.mp4")
        assertFalse(FileActions.isInside(sibling, root))
    }

    @Test
    fun isInsideRejectsParentTraversal() {
        val root = File(temp.root, "Download/Nazzil")
        val outside = File(root, "../secret.txt")
        assertFalse(FileActions.isInside(outside, root))
    }

    @Test
    fun canDeleteAcceptsSingleCompletedFileInsideDownloads() {
        val root = File(temp.root, "Download")
        val file = File(root, "Nazzil/video.mp4")
        assertTrue(FileActions.canDelete(task(file.absolutePath), root))
    }

    @Test
    fun canDeleteRejectsPlaylist() {
        val root = File(temp.root, "Download")
        val file = File(root, "Nazzil/video.mp4")
        assertFalse(FileActions.canDelete(task(file.absolutePath, isPlaylist = true), root))
    }

    @Test
    fun canDeleteRejectsFileOutsideDownloads() {
        val root = File(temp.root, "Download")
        val file = File(temp.root, "other/video.mp4")
        assertFalse(FileActions.canDelete(task(file.absolutePath), root))
    }

    @Test
    fun canDeleteRejectsMissingOutputPath() {
        assertFalse(FileActions.canDelete(task(null), File(temp.root, "Download")))
    }
}
