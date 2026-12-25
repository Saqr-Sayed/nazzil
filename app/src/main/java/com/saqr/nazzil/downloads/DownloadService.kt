package com.saqr.nazzil.downloads

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaScannerConnection
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.saqr.nazzil.NazzilApp
import com.saqr.nazzil.data.TaskLog
import com.saqr.nazzil.data.TaskQueue
import com.saqr.nazzil.data.TaskStatus
import com.saqr.nazzil.di.AppContainer
import com.saqr.nazzil.engine.DownloadArgsBuilder
import com.saqr.nazzil.engine.DownloadOptions
import com.saqr.nazzil.engine.EngineManager
import com.saqr.nazzil.engine.ErrorClassifier
import com.saqr.nazzil.engine.ErrorCode
import com.saqr.nazzil.engine.EngineResult
import com.saqr.nazzil.engine.InfoJsonReuse
import com.saqr.nazzil.engine.OutputUpdate
import com.saqr.nazzil.engine.ParserState
import com.saqr.nazzil.engine.YtDlpOutputParser
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var container: AppContainer
    private lateinit var taskStore: com.saqr.nazzil.data.TaskStore
    private lateinit var engine: EngineManager
    private lateinit var settingsRepo: com.saqr.nazzil.data.SettingsRepository

    private val schedulerMutex = Mutex()
    private val running = ConcurrentHashMap<String, Job>()
    private val logs = ConcurrentHashMap<String, StringBuilder>()
    private val parserStates = ConcurrentHashMap<String, ParserState>()
    private val lastLogWrite = ConcurrentHashMap<String, Long>()

    @Volatile
    private var shuttingDown = false

    override fun onCreate() {
        super.onCreate()
        container = (application as NazzilApp).container
        taskStore = container.taskStore
        engine = container.engine
        settingsRepo = container.settings
        DownloadNotifications.createChannel(this)

        scope.launch {
            combine(
                taskStore.tasks
                    .map { list ->
                        list.filter { it.status == TaskStatus.QUEUED }.map { it.id } + "#" + list.count { it.status.isActive }
                    }
                    .distinctUntilChanged(),
                settingsRepo.settings.map { it.maxConcurrent }.distinctUntilChanged(),
            ) { _, _ -> Unit }.collect { requestSchedule() }
        }
        scope.launch {
            while (isActive) {
                val snapshot = taskStore.snapshot()
                if (snapshot.any { it.status == TaskStatus.QUEUED || it.status.isActive }) {
                    DownloadNotifications.updateProgress(applicationContext, snapshot)
                }
                delay(NOTIFY_INTERVAL_MS)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureForeground()
        if (intent?.action == ACTION_STOP_PROCESS) {
            intent.getStringExtra(EXTRA_TASK_ID)?.let { stopTask(it) }
        }
        requestSchedule()
        return START_NOT_STICKY
    }

    private fun requestSchedule() {
        scope.launch {
            try {
                schedule()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    private fun ensureForeground() {
        val notification = DownloadNotifications.buildProgress(this, taskStore.snapshot()).build()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        ServiceCompat.startForeground(this, DownloadNotifications.PROGRESS_NOTIFICATION_ID, notification, type)
    }

    private fun stopTask(id: String) {
        engine.cancel(id)
        running[id]?.cancel()
    }

    private suspend fun schedule() {
        if (shuttingDown) return
        schedulerMutex.withLock {
            if (shuttingDown) return
            val max = settingsRepo.settings.value.maxConcurrent.coerceIn(1, 3)
            while (running.size < max) {
                val tasks = taskStore.snapshot()
                val runningIds = running.keys.toSet()
                val runningUrls = tasks.filter { it.id in runningIds }.map { it.url }.toSet()
                // A task that is still winding down after pause/remove must finish before it can start again,
                // and two simultaneous downloads of the same URL would fight over the same output file.
                val candidate = TaskQueue.nextQueued(tasks, excludedIds = runningIds, excludedUrls = runningUrls) ?: break
                val started = try {
                    taskStore.markDownloading(candidate.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    break
                } ?: continue
                val job = scope.launch(start = CoroutineStart.LAZY) {
                    try {
                        runTask(started)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
                running[started.id] = job
                job.invokeOnCompletion {
                    running.remove(started.id, job)
                    if (!shuttingDown) requestSchedule()
                }
                job.start()
            }
            if (running.isEmpty() && TaskQueue.nextQueued(taskStore.snapshot()) == null) {
                withContext(Dispatchers.Main.immediate) {
                    ServiceCompat.stopForeground(this@DownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    private suspend fun applyUpdate(id: String, update: OutputUpdate) {
        val current = taskStore.get(id) ?: return
        if (!current.status.isActive) return
        val next = TaskTransitions.afterUpdate(current.status, update)
        if (next != current.status) taskStore.setActiveStatus(id, next)
        taskStore.updateProgress(
            id,
            update.progress ?: current.progress,
            update.speedBytesPerSec,
            update.etaSeconds,
            update.playlistIndex,
            update.playlistCount,
        )
    }

    private suspend fun runTask(task: com.saqr.nazzil.data.DownloadTask) {
        val log = StringBuilder()
        var parserState = ParserState()
        logs[task.id] = log
        parserStates[task.id] = parserState
        lastLogWrite[task.id] = 0L

        fun appendLog(raw: String) {
            val clean = raw.trimEnd()
            if (clean.isEmpty()) return
            log.append(clean).append('\n')
            if (log.length > TaskLog.MAX_CHARS + 50_000) log.delete(0, log.length - TaskLog.MAX_CHARS)
        }

        val options: DownloadOptions = try {
            Json { ignoreUnknownKeys = true }.decodeFromString(DownloadOptions.serializer(), task.optionsJson)
        } catch (e: Exception) {
            val detail = "Invalid task options: ${e.message}"
            taskStore.markFailed(task.id, ErrorCode.PROCESS_FAILED, detail, detail)
            logs.remove(task.id); parserStates.remove(task.id); lastLogWrite.remove(task.id)
            return
        }
        // Per-task temp folder keeps partial/fragment files isolated between concurrent downloads and across pause/resume.
        val taskTempDir = File(container.tempDir, task.id).apply { mkdirs() }
        val savedInfoPath = options.infoJsonFile?.takeIf { isSafeTempInfoFile(it, task.id) }
        var attemptOptions = if (savedInfoPath != null) options else options.copy(infoJsonFile = null)
        var usedInfoJson = savedInfoPath != null

        try {
            var result: EngineResult
            while (true) {
                val built = DownloadArgsBuilder.build(attemptOptions, container.archiveFile, taskTempDir.absolutePath)
                val request = YoutubeDLRequest(task.url).apply { addCommands(built.args) }
                val updates = Channel<OutputUpdate>(Channel.UNLIMITED)
                var transferStarted = false
                result = coroutineScope {
                    val consumer = launch {
                        for (u in updates) {
                            try {
                                applyUpdate(task.id, u)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Throwable) {
                            }
                        }
                    }
                    val res = engine.runDownload(request, task.id) { line ->
                        appendLog(line)
                        val parsed = try {
                            YtDlpOutputParser.parse(line, parserState)
                        } catch (_: Exception) {
                            null
                        }
                        if (parsed != null) {
                            if (parsed.finalPath != null || parsed.progress != null) transferStarted = true
                            updates.trySend(parsed)
                        }
                        val now = System.currentTimeMillis()
                        if (now - (lastLogWrite[task.id] ?: 0L) >= LOG_DB_INTERVAL_MS) {
                            lastLogWrite[task.id] = now
                            taskStore.setLog(task.id, log.toString())
                        }
                    }
                    updates.close()
                    consumer.join()
                    res
                }
                if (InfoJsonReuse.shouldFallback(usedInfoJson, result.success, result.cancelled, transferStarted)) {
                    runCatching { File(savedInfoPath ?: "").delete() }
                    appendLog("[nazzil] Cached analysis data failed before download started; retrying with fresh extraction")
                    usedInfoJson = false
                    attemptOptions = options.copy(infoJsonFile = null)
                    parserState = ParserState()
                    parserStates[task.id] = parserState
                    continue
                }
                break
            }

            val current = taskStore.get(task.id) ?: return
            if (!result.success) {
                val detail = result.detail.orEmpty().trim()
                if (detail.isNotEmpty() && !log.contains(detail)) appendLog(detail)
            }
            val next = TaskTransitions.afterResult(current.status, result.success)
            when (next) {
                TaskStatus.COMPLETED -> finalizeCompleted(task, parserState, attemptOptions, log.toString())
                TaskStatus.FAILED -> {
                    val errorSource = result.detail?.takeIf { it.isNotBlank() } ?: log.toString()
                    val detail = result.detail?.trim().orEmpty().ifBlank { logTail(log.toString()) }
                    val code = if (result.cancelled) ErrorCode.CANCELLED else ErrorClassifier.classify(errorSource)
                    taskStore.markFailed(task.id, code, detail.ifBlank { "yt-dlp failed" }, log.toString())
                    DownloadNotifications.notifyFinished(applicationContext, task.id, task.title.ifBlank { task.url }, false)
                }
                else -> taskStore.setLog(task.id, log.toString())
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                val current = taskStore.get(task.id)
                if (current != null && current.status.isActive) {
                    taskStore.markPaused(task.id)
                }
                taskStore.setLog(task.id, log.toString())
            }
            throw e
        } catch (e: Throwable) {
            val detail = e.message ?: e.javaClass.simpleName
            appendLog(detail)
            val current = taskStore.get(task.id)
            if (current != null && TaskTransitions.afterResult(current.status, false) == TaskStatus.FAILED) {
                taskStore.markFailed(task.id, ErrorClassifier.classify(detail), detail, log.toString())
                DownloadNotifications.notifyFinished(applicationContext, task.id, task.title.ifBlank { task.url }, false)
            } else if (current != null) {
                taskStore.setLog(task.id, log.toString())
            }
        } finally {
            logs.remove(task.id)
            parserStates.remove(task.id)
            lastLogWrite.remove(task.id)
        }
    }

    private suspend fun finalizeCompleted(
        task: com.saqr.nazzil.data.DownloadTask,
        parserState: ParserState,
        options: DownloadOptions,
        logText: String,
    ) {
        val candidate = parserState.lastPath?.takeIf { it.isNotBlank() }
        val existing = candidate?.let { File(it) }?.takeIf { it.isFile }
        val path = existing?.absolutePath ?: candidate
        val dir = existing?.parentFile?.absolutePath ?: options.outputDir.takeIf { it.isNotBlank() }
        val size = existing?.length()
        taskStore.markCompleted(task.id, path, dir, size, logText)
        val scan = listOfNotNull(
            path?.takeIf { File(it).exists() },
            dir?.takeIf { File(it).exists() },
        ).distinct()
        if (scan.isNotEmpty()) {
            runCatching { MediaScannerConnection.scanFile(applicationContext, scan.toTypedArray(), null, null) }
        }
        DownloadNotifications.notifyFinished(applicationContext, task.id, task.title.ifBlank { task.url }, true)
        runCatching { File(container.tempDir, task.id).deleteRecursively() }
    }

    private fun logTail(log: String): String =
        log.trim().takeLast(1200).trim()

    private fun isSafeTempInfoFile(path: String, taskId: String): Boolean {
        val dir = runCatching { File(container.tempDir, taskId).canonicalFile }.getOrNull() ?: return false
        val file = runCatching { File(path).canonicalFile }.getOrNull() ?: return false
        return file.parentFile == dir && file.name == InfoJsonReuse.INFO_FILE_NAME && file.isFile
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ dataSync timeout: stopSelf triggers onDestroy, which cancels running jobs;
        // runTask's cancellation handler marks those tasks PAUSED. Queued tasks stay queued.
        stopSelf()
    }

    override fun onDestroy() {
        shuttingDown = true
        val ids = running.keys.toList()
        ids.forEach { engine.cancel(it) }
        running.values.toList().forEach { it.cancel() }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP_PROCESS = "com.saqr.nazzil.action.STOP_PROCESS"
        const val EXTRA_TASK_ID = "task_id"
        private const val NOTIFY_INTERVAL_MS = 750L
        private const val LOG_DB_INTERVAL_MS = 750L

        fun start(context: Context) {
            val intent = Intent(context, DownloadService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopProcess(context: Context, taskId: String) {
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_STOP_PROCESS)
                .putExtra(EXTRA_TASK_ID, taskId)
            runCatching { context.startService(intent) }
        }
    }
}
