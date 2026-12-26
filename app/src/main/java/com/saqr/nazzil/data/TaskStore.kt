package com.saqr.nazzil.data

import android.content.Context
import com.saqr.nazzil.engine.ErrorCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TaskStore(private val db: TaskDao, scope: CoroutineScope) {
    constructor(context: Context, scope: CoroutineScope) : this(AppDatabase(context.applicationContext), scope)

    private val lock = Any()
    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    // Single ordered write queue: SQLite writes never race or reorder each other.
    private val ops = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val lastProgressDbWrite = HashMap<String, Long>()

    init {
        val loaded = db.readAll()
        val now = System.currentTimeMillis()
        val recovered = mutableListOf<DownloadTask>()
        val normalized = loaded.map { t ->
            if (t.status == TaskStatus.DOWNLOADING || t.status == TaskStatus.PROCESSING) {
                val paused = t.copy(status = TaskStatus.PAUSED, speedBytesPerSec = null, etaSeconds = null, updatedAt = now)
                recovered += paused
                paused
            } else t
        }
        _tasks.value = TaskOrdering.sort(normalized)
        recovered.forEach { runCatching { db.updateFull(it) } }
        scope.launch(Dispatchers.IO) {
            for (op in ops) runCatching { op() }
        }
    }

    /** Completes only after [op] succeeded; a failed write is rethrown to the caller instead of silently dropped. */
    private suspend fun submit(op: suspend () -> Unit) {
        val done = CompletableDeferred<Unit>()
        ops.send {
            try {
                op()
                done.complete(Unit)
            } catch (e: Throwable) {
                done.completeExceptionally(e)
            }
        }
        done.await()
    }

    private fun enqueue(op: suspend () -> Unit) {
        ops.trySend(op)
    }

    private fun mutate(
        id: String,
        resort: Boolean = true,
        transform: (DownloadTask) -> DownloadTask?,
    ): DownloadTask? {
        synchronized(lock) {
            val list = _tasks.value
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return null
            val updated = transform(list[idx]) ?: return null
            val mutable = list.toMutableList()
            mutable[idx] = updated
            _tasks.value = if (resort) TaskOrdering.sort(mutable) else mutable
            return updated
        }
    }

    /** Applies [transform] in memory and persists it, restoring the previous task if SQLite rejects the write. */
    private suspend fun mutateAndPersist(
        id: String,
        writeLog: Boolean = false,
        transform: (DownloadTask) -> DownloadTask?,
    ): DownloadTask? {
        var before: DownloadTask? = null
        val updated = synchronized(lock) {
            val list = _tasks.value
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return null
            val old = list[idx]
            val changed = transform(old) ?: return null
            before = old
            val mutable = list.toMutableList()
            mutable[idx] = changed
            _tasks.value = TaskOrdering.sort(mutable)
            changed
        }
        val previous = before!!
        return try {
            submit {
                db.updateFull(updated)
                if (writeLog || previous.log != updated.log) db.updateLog(updated.id, updated.log)
            }
            updated
        } catch (e: Throwable) {
            synchronized(lock) {
                val list = _tasks.value
                val idx = list.indexOfFirst { it.id == id }
                if (idx >= 0 && list[idx] == updated) {
                    val mutable = list.toMutableList()
                    mutable[idx] = previous
                    _tasks.value = TaskOrdering.sort(mutable)
                }
            }
            throw e
        }
    }

    fun snapshot(): List<DownloadTask> = _tasks.value

    fun get(id: String): DownloadTask? = _tasks.value.firstOrNull { it.id == id }

    fun hasActiveOrQueued(): Boolean = _tasks.value.any { it.status == TaskStatus.QUEUED || it.status.isActive }

    fun activeCount(): Int = _tasks.value.count { it.status.isActive }

    /** Oldest queued task, so the queue drains in FIFO order. */
    fun nextQueued(): DownloadTask? = TaskQueue.nextQueued(_tasks.value)

    suspend fun create(task: DownloadTask) {
        val previous: List<DownloadTask>
        synchronized(lock) {
            previous = _tasks.value
            _tasks.value = TaskOrdering.sort(previous.filter { it.id != task.id } + task)
        }
        try {
            submit { db.insert(task) }
        } catch (e: Throwable) {
            synchronized(lock) {
                if (_tasks.value.any { it.id == task.id && it == task }) _tasks.value = previous
            }
            throw e
        }
    }

    suspend fun requeue(id: String): DownloadTask? {
        val now = System.currentTimeMillis()
        return mutateAndPersist(id, writeLog = true) { t ->
            if (t.status != TaskStatus.PAUSED && t.status != TaskStatus.FAILED && t.status != TaskStatus.QUEUED) return@mutateAndPersist null
            t.copy(
                status = TaskStatus.QUEUED, progress = 0f, speedBytesPerSec = null, etaSeconds = null,
                itemIndex = null, errorCode = null, errorDetail = null, finishedAt = null,
                outputPath = null, fileSizeBytes = null, log = "", updatedAt = now,
            )
        }
    }

    suspend fun markDownloading(id: String): DownloadTask? {
        val now = System.currentTimeMillis()
        return mutateAndPersist(id) { t ->
            if (t.status != TaskStatus.QUEUED && t.status != TaskStatus.DOWNLOADING) return@mutateAndPersist null
            t.copy(
                status = TaskStatus.DOWNLOADING, progress = 0f, speedBytesPerSec = null, etaSeconds = null,
                errorCode = null, errorDetail = null, finishedAt = null, updatedAt = now,
            )
        }
    }

    /** Switches between DOWNLOADING and PROCESSING for an already-active task (e.g. playlist item boundaries). */
    suspend fun setActiveStatus(id: String, status: TaskStatus): DownloadTask? {
        if (status != TaskStatus.DOWNLOADING && status != TaskStatus.PROCESSING) return null
        val now = System.currentTimeMillis()
        return mutateAndPersist(id) { t ->
            if (!t.status.isActive || t.status == status) return@mutateAndPersist null
            t.copy(status = status, updatedAt = now)
        }
    }

    suspend fun markProcessing(id: String): DownloadTask? {
        val now = System.currentTimeMillis()
        return mutateAndPersist(id) { t ->
            if (t.status != TaskStatus.DOWNLOADING && t.status != TaskStatus.PROCESSING) return@mutateAndPersist null
            if (t.status == TaskStatus.PROCESSING) return@mutateAndPersist null
            t.copy(status = TaskStatus.PROCESSING, updatedAt = now)
        }
    }

    suspend fun markPaused(id: String): DownloadTask? {
        val now = System.currentTimeMillis()
        return mutateAndPersist(id) { t ->
            if (t.status != TaskStatus.DOWNLOADING && t.status != TaskStatus.PROCESSING && t.status != TaskStatus.QUEUED) return@mutateAndPersist null
            t.copy(status = TaskStatus.PAUSED, speedBytesPerSec = null, etaSeconds = null, updatedAt = now)
        }
    }

    fun updateProgress(
        id: String, progress: Float, speed: Long?, eta: Long?, itemIndex: Int?, itemCount: Int?, forceDb: Boolean = false,
    ) {
        val now = System.currentTimeMillis()
        var snapshot: DownloadTask? = null
        synchronized(lock) {
            val list = _tasks.value
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return
            val t = list[idx]
            if (t.status != TaskStatus.DOWNLOADING && t.status != TaskStatus.PROCESSING) return
            val updated = t.copy(
                progress = progress.coerceIn(0f, 99.9f),
                // A missing value means the current status line had no speed/ETA (stall or retry); never show stale numbers.
                speedBytesPerSec = speed,
                etaSeconds = eta,
                itemIndex = itemIndex ?: t.itemIndex,
                itemCount = itemCount ?: t.itemCount,
                updatedAt = now,
            )
            val mutable = list.toMutableList()
            mutable[idx] = updated
            _tasks.value = mutable
            val last = lastProgressDbWrite[id] ?: 0L
            if (forceDb || now - last >= PROGRESS_DB_INTERVAL_MS) {
                lastProgressDbWrite[id] = now
                snapshot = updated
            }
        }
        snapshot?.let { s ->
            enqueue { db.updateProgressRow(s.id, s.progress, s.speedBytesPerSec, s.etaSeconds, s.itemIndex, s.itemCount, s.updatedAt) }
        }
    }

    /** Loads a stored log on demand (for example after process death) without writing it back. */
    suspend fun loadLog(id: String): String? {
        val current = get(id) ?: return null
        if (current.log.isNotEmpty()) return current.log
        val stored = withContext(Dispatchers.IO) { db.readLog(id) }.orEmpty()
        if (stored.isNotEmpty()) {
            mutate(id, resort = false) { t -> if (t.log.isEmpty()) t.copy(log = TaskLog.cap(stored)) else null }
        }
        return stored
    }

    /** Log-only update: keeps ordering untouched and persists through the ordered queue. */
    fun setLog(id: String, log: String) {
        val capped = TaskLog.cap(log)
        val updated = mutate(id, resort = false) { t -> if (t.log == capped) null else t.copy(log = capped) } ?: return
        enqueue { db.updateLog(updated.id, capped) }
    }

    suspend fun markCompleted(
        id: String, outputPath: String?, outputDir: String?, fileSize: Long?, log: String,
    ): DownloadTask? {
        val now = System.currentTimeMillis()
        val updated = mutateAndPersist(id, writeLog = true) { t ->
            t.copy(
                status = TaskStatus.COMPLETED, progress = 100f, speedBytesPerSec = null, etaSeconds = null,
                errorCode = null, errorDetail = null, outputPath = outputPath ?: t.outputPath,
                outputDir = outputDir ?: t.outputDir, fileSizeBytes = fileSize, finishedAt = now,
                updatedAt = now, log = TaskLog.cap(log),
            )
        } ?: return null
        lastProgressDbWrite.remove(id)
        return updated
    }

    suspend fun markFailed(id: String, code: ErrorCode, detail: String?, log: String): DownloadTask? {
        val now = System.currentTimeMillis()
        val updated = mutateAndPersist(id, writeLog = true) { t ->
            // Never overwrite a pause request or a finished task with a failure.
            if (t.status == TaskStatus.PAUSED || t.status == TaskStatus.COMPLETED) return@mutateAndPersist null
            t.copy(
                status = TaskStatus.FAILED, errorCode = code, errorDetail = detail?.take(4000),
                speedBytesPerSec = null, etaSeconds = null, finishedAt = now, updatedAt = now,
                log = TaskLog.cap(log),
            )
        } ?: return null
        lastProgressDbWrite.remove(id)
        return updated
    }

    suspend fun delete(id: String) {
        var removed: DownloadTask? = null
        synchronized(lock) {
            removed = _tasks.value.firstOrNull { it.id == id } ?: return
            _tasks.value = _tasks.value.filter { it.id != id }
        }
        val task = removed ?: return
        lastProgressDbWrite.remove(id)
        try {
            submit { db.delete(id) }
        } catch (e: Throwable) {
            synchronized(lock) {
                if (_tasks.value.none { it.id == id }) _tasks.value = TaskOrdering.sort(_tasks.value + task)
            }
            throw e
        }
    }

    suspend fun clearOutput(id: String): DownloadTask? {
        val now = System.currentTimeMillis()
        return mutateAndPersist(id) { t -> t.copy(outputPath = null, fileSizeBytes = null, updatedAt = now) }
    }

    companion object {
        const val PROGRESS_DB_INTERVAL_MS = 750L
    }
}
