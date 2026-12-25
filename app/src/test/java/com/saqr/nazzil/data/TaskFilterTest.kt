package com.saqr.nazzil.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskFilterTest {
    private fun task(id: String, status: TaskStatus) =
        DownloadTask(id = id, url = "https://example.com/$id", status = status)

    private val tasks = listOf(
        task("q", TaskStatus.QUEUED),
        task("d", TaskStatus.DOWNLOADING),
        task("p", TaskStatus.PROCESSING),
        task("c", TaskStatus.COMPLETED),
        task("f", TaskStatus.FAILED),
        task("s", TaskStatus.PAUSED),
    )

    @Test
    fun allKeepsEveryTaskInOrder() {
        assertEquals(listOf("q", "d", "p", "c", "f", "s"), filterTasks(tasks, TaskFilter.ALL).map { it.id })
    }

    @Test
    fun activeIncludesQueuedDownloadingAndProcessing() {
        assertEquals(listOf("q", "d", "p"), filterTasks(tasks, TaskFilter.ACTIVE).map { it.id })
    }

    @Test
    fun completedReturnsOnlyCompleted() {
        assertEquals(listOf("c"), filterTasks(tasks, TaskFilter.COMPLETED).map { it.id })
    }

    @Test
    fun attentionIncludesFailedAndPaused() {
        assertEquals(listOf("f", "s"), filterTasks(tasks, TaskFilter.ATTENTION).map { it.id })
    }
}
