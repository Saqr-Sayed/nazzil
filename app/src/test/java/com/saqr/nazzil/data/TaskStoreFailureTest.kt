package com.saqr.nazzil.data

import com.saqr.nazzil.engine.ErrorCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskStoreFailureTest {
    private class FakeTaskDao : TaskDao {
        val rows = LinkedHashMap<String, DownloadTask>()
        var failInsert = false
        var failUpdate = false
        var failDelete = false

        // Mirrors AppDatabase: task loads never carry the log column, and state updates never write it.
        override fun readAll(): List<DownloadTask> = rows.values.map { it.copy(log = "") }

        override fun readLog(id: String): String? = rows[id]?.log

        override fun insert(task: DownloadTask) {
            if (failInsert) throw IllegalStateException("disk full")
            rows[task.id] = task
        }

        override fun updateFull(task: DownloadTask) {
            if (failUpdate) throw IllegalStateException("disk full")
            val current = rows[task.id] ?: throw IllegalStateException("missing row")
            rows[task.id] = task.copy(log = current.log)
        }

        override fun updateProgressRow(
            id: String, progress: Float, speed: Long?, eta: Long?, itemIndex: Int?, itemCount: Int?, updatedAt: Long,
        ) {
            val current = rows[id] ?: return
            rows[id] = current.copy(
                progress = progress, speedBytesPerSec = speed, etaSeconds = eta,
                itemIndex = itemIndex, itemCount = itemCount, updatedAt = updatedAt,
            )
        }

        override fun updateLog(id: String, log: String) {
            val current = rows[id] ?: return
            rows[id] = current.copy(log = log)
        }

        override fun delete(id: String) {
            if (failDelete) throw IllegalStateException("disk full")
            rows.remove(id)
        }
    }

    private fun task(id: String, created: Long = 1) =
        DownloadTask(id = id, url = "https://example.com/$id", createdAt = created)

    private fun withStore(dao: FakeTaskDao, block: suspend (TaskStore, FakeTaskDao) -> Unit) = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            block(TaskStore(dao, scope), dao)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun insertFailureIsReportedAndRolledBack() = withStore(FakeTaskDao()) { store, dao ->
        dao.failInsert = true
        val error = runCatching { store.create(task("a")) }.exceptionOrNull()
        assertNotNull(error)
        assertTrue(store.snapshot().isEmpty())
        assertTrue(dao.rows.isEmpty())

        dao.failInsert = false
        store.create(task("b"))
        assertEquals(listOf("b"), store.snapshot().map { it.id })
        assertEquals(setOf("b"), dao.rows.keys)
    }

    @Test
    fun finalUpdateFailureIsReportedAndRollsBackTask() = withStore(FakeTaskDao()) { store, dao ->
        store.create(task("a"))
        store.markDownloading("a")
        dao.failUpdate = true

        val error = runCatching { store.markCompleted("a", "/x.mp4", "/x", 10, "log") }.exceptionOrNull()

        assertNotNull(error)
        val task = store.get("a")!!
        assertEquals(TaskStatus.DOWNLOADING, task.status)
        assertNull(task.outputPath)
        assertEquals(TaskStatus.DOWNLOADING, dao.rows["a"]!!.status)

        dao.failUpdate = false
        store.markFailed("a", ErrorCode.PROCESS_FAILED, "boom", "log")
        assertEquals(TaskStatus.FAILED, store.get("a")!!.status)
        assertEquals(TaskStatus.FAILED, dao.rows["a"]!!.status)
    }

    @Test
    fun missingSpeedAndEtaClearPreviousValues() = withStore(FakeTaskDao()) { store, _ ->
        store.create(task("a"))
        store.markDownloading("a")
        store.updateProgress("a", 10f, 1024L, 30L, null, null)
        assertEquals(1024L, store.get("a")!!.speedBytesPerSec)
        assertEquals(30L, store.get("a")!!.etaSeconds)

        store.updateProgress("a", 11f, null, null, null, null)

        assertNull(store.get("a")!!.speedBytesPerSec)
        assertNull(store.get("a")!!.etaSeconds)
    }

    @Test
    fun reloadedStoreKeepsStoredLogWhenStateChanges() = runBlocking {
        val dao = FakeTaskDao()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val store = TaskStore(dao, scope)
            store.create(task("a"))
            store.markDownloading("a")
            store.setLog("a", "line-1\nline-2")
            withTimeout(5_000) {
                while (dao.rows["a"]?.log != "line-1\nline-2") delay(10)
            }

            // Process death: a new store loads rows without logs.
            val second = TaskStore(dao, scope)
            assertEquals("", second.get("a")!!.log)
            second.markPaused("a")
            assertEquals("line-1\nline-2", dao.rows["a"]!!.log)

            assertEquals("line-1\nline-2", second.loadLog("a"))
            assertEquals("line-1\nline-2", second.get("a")!!.log)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun requeueClearsLogEvenWhenItWasNotLoaded() = runBlocking {
        val dao = FakeTaskDao()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val store = TaskStore(dao, scope)
            store.create(task("a"))
            store.markDownloading("a")
            store.setLog("a", "old attempt")
            withTimeout(5_000) {
                while (dao.rows["a"]?.log != "old attempt") delay(10)
            }
            store.markPaused("a")

            val second = TaskStore(dao, scope)
            second.requeue("a")

            assertEquals("", dao.rows["a"]!!.log)
            assertEquals("", second.get("a")!!.log)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun pauseAndDeleteFailuresKeepMemoryInSyncWithDisk() = withStore(FakeTaskDao()) { store, dao ->
        store.create(task("a"))
        store.markDownloading("a")
        dao.failUpdate = true
        assertNotNull(runCatching { store.markPaused("a") }.exceptionOrNull())
        assertEquals(TaskStatus.DOWNLOADING, store.get("a")!!.status)

        dao.failUpdate = false
        dao.failDelete = true
        assertNotNull(runCatching { store.delete("a") }.exceptionOrNull())
        assertEquals(TaskStatus.DOWNLOADING, store.get("a")!!.status)
        assertEquals(TaskStatus.DOWNLOADING, dao.rows["a"]!!.status)
    }
}
