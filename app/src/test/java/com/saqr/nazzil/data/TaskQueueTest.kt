package com.saqr.nazzil.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskQueueTest {
    private fun task(id: String, status: TaskStatus, url: String = "https://example.com/$id", created: Long = 1) =
        DownloadTask(id = id, url = url, status = status, createdAt = created)

    @Test
    fun picksOldestQueuedTask() {
        val tasks = listOf(
            task("b", TaskStatus.QUEUED, created = 20),
            task("a", TaskStatus.QUEUED, created = 10),
            task("c", TaskStatus.DOWNLOADING, created = 5),
        )
        assertEquals("a", TaskQueue.nextQueued(tasks)?.id)
    }

    @Test
    fun runningIdIsNeverHandedOutAgain() {
        val tasks = listOf(task("a", TaskStatus.QUEUED, created = 10), task("b", TaskStatus.QUEUED, created = 20))
        assertEquals("b", TaskQueue.nextQueued(tasks, excludedIds = setOf("a"))?.id)
    }

    @Test
    fun duplicateUrlWaitsForRunningTask() {
        val tasks = listOf(
            task("dup", TaskStatus.QUEUED, url = "https://example.com/v", created = 10),
            task("other", TaskStatus.QUEUED, url = "https://example.com/o", created = 20),
        )
        assertEquals("other", TaskQueue.nextQueued(tasks, excludedUrls = setOf("https://example.com/v"))?.id)
        assertNull(TaskQueue.nextQueued(tasks.take(1), excludedUrls = setOf("https://example.com/v")))
    }
}
