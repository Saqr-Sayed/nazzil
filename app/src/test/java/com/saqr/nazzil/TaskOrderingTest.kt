package com.saqr.nazzil

import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskOrdering
import com.saqr.nazzil.data.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskOrderingTest {
    private fun task(id: String, status: TaskStatus, created: Long) =
        DownloadTask(id = id, url = "https://example.com/$id", status = status, createdAt = created)

    @Test
    fun activeTasksComeFirstThenCompletedNewestFirst() {
        val tasks = listOf(
            task("done-old", TaskStatus.COMPLETED, 10),
            task("failed", TaskStatus.FAILED, 20),
            task("paused", TaskStatus.PAUSED, 30),
            task("queued", TaskStatus.QUEUED, 40),
            task("processing", TaskStatus.PROCESSING, 50),
            task("downloading", TaskStatus.DOWNLOADING, 60),
            task("done-new", TaskStatus.COMPLETED, 70),
        )
        val ordered = TaskOrdering.sort(tasks).map { it.id }
        assertEquals(
            listOf("downloading", "processing", "queued", "paused", "failed", "done-new", "done-old"),
            ordered,
        )
    }

    @Test
    fun newestFirstInsideSameStatus() {
        val tasks = listOf(
            task("a", TaskStatus.QUEUED, 100),
            task("b", TaskStatus.QUEUED, 300),
            task("c", TaskStatus.QUEUED, 200),
            task("d", TaskStatus.COMPLETED, 50),
            task("e", TaskStatus.COMPLETED, 150),
        )
        assertEquals(listOf("b", "c", "a", "e", "d"), TaskOrdering.sort(tasks).map { it.id })
    }

    @Test
    fun emptyListStaysEmpty() {
        assertEquals(emptyList<DownloadTask>(), TaskOrdering.sort(emptyList()))
    }
}
