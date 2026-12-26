package com.saqr.nazzil.engine

import android.content.Context
import android.content.SharedPreferences
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDL.CanceledException
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

sealed interface EngineState {
    data object Idle : EngineState
    data class Initializing(val phase: InitPhase) : EngineState
    data class Ready(val version: String) : EngineState
    data class Failed(val detail: String) : EngineState
}

enum class InitPhase { CORE, FFMPEG, ARIA2, FINALIZING }

sealed interface UpdateOutcome {
    data class Updated(val version: String) : UpdateOutcome
    data class UpToDate(val version: String) : UpdateOutcome
    data class RolledBack(val detail: String) : UpdateOutcome
    data class Failed(val detail: String) : UpdateOutcome
}

data class EngineResult(val success: Boolean, val detail: String? = null, val cancelled: Boolean = false)

data class AnalysisResult(val info: MediaInfo, val rawJson: String)

class AnalysisException(val code: ErrorCode, detail: String?) : Exception(detail, null)

class EngineManager(context: Context) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow<EngineState>(EngineState.Idle)
    val state: StateFlow<EngineState> = _state.asStateFlow()
    private val initMutex = Mutex()

    // Engine update replaces the yt-dlp binary, so it waits for running processes to drain and blocks new ones.
    private val gate = Mutex()
    private var activeExecutions = 0
    private var updateInProgress = false
    private var updateDone: CompletableDeferred<Unit>? = null
    private var allIdle: CompletableDeferred<Unit>? = null
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    private val ytdlpBinary: File
        get() = File(File(File(appContext.noBackupFilesDir, "youtubedl-android"), "yt-dlp"), "yt-dlp")

    private val ytdlpPrefs: SharedPreferences
        get() = appContext.getSharedPreferences("youtubedl-android", Context.MODE_PRIVATE)

    suspend fun initialize() {
        initMutex.withLock {
            if (_state.value is EngineState.Ready) return@withLock
            try {
                _state.value = EngineState.Initializing(InitPhase.CORE)
                withContext(Dispatchers.IO) { YoutubeDL.getInstance().init(appContext) }
                _state.value = EngineState.Initializing(InitPhase.FFMPEG)
                withContext(Dispatchers.IO) { FFmpeg.getInstance().init(appContext) }
                _state.value = EngineState.Initializing(InitPhase.ARIA2)
                withContext(Dispatchers.IO) { Aria2c.getInstance().init(appContext) }
                _state.value = EngineState.Initializing(InitPhase.FINALIZING)
                val v = readVersionOrThrow()
                _state.value = EngineState.Ready(v)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = EngineState.Failed(describe(e))
            }
        }
    }

    suspend fun ensureReady(): Boolean {
        if (_state.value is EngineState.Ready) return true
        initialize()
        return _state.value is EngineState.Ready
    }

    private suspend fun <T> runExecution(block: suspend () -> T): T {
        while (true) {
            val waitFor = gate.withLock {
                if (!updateInProgress) {
                    activeExecutions++
                    null
                } else updateDone
            }
            if (waitFor == null) break
            waitFor.await()
        }
        try {
            return block()
        } finally {
            gate.withLock {
                activeExecutions--
                if (activeExecutions == 0) {
                    allIdle?.complete(Unit)
                    allIdle = null
                }
            }
        }
    }

    private suspend fun <T> runUpdate(block: suspend () -> T): T {
        while (true) {
            val waitFor = gate.withLock {
                if (!updateInProgress) {
                    updateInProgress = true
                    updateDone = CompletableDeferred()
                    null
                } else updateDone
            }
            if (waitFor == null) break
            waitFor.await()
        }
        try {
            while (true) {
                val waitFor = gate.withLock {
                    if (activeExecutions == 0) null
                    else allIdle ?: CompletableDeferred<Unit>().also { allIdle = it }
                }
                if (waitFor == null) break
                waitFor.await()
            }
            return block()
        } finally {
            gate.withLock {
                updateInProgress = false
                updateDone?.complete(Unit)
                updateDone = null
            }
        }
    }

    private fun describe(e: Throwable): String {
        val parts = generateSequence(e) { it.cause }.mapNotNull { it.message?.takeIf(String::isNotBlank) }.distinct().toList()
        return parts.joinToString(" · ").ifBlank { e.javaClass.simpleName }
    }

    private suspend fun readVersionOrThrow(): String {
        val out = StringBuilder()
        val request = YoutubeDLRequest(emptyList()).apply {
            addOption("--version")
            addOption("--ignore-config")
        }
        withContext(Dispatchers.IO) {
            YoutubeDL.getInstance().execute(request, null) { _, _, line ->
                val t = line.trim()
                if (t.isNotEmpty()) {
                    synchronized(out) {
                        if (out.isNotEmpty()) out.append('\n')
                        out.append(t)
                    }
                }
            }
        }
        val text = synchronized(out) { out.toString().trim() }
        return text.lines().lastOrNull { it.isNotBlank() }?.trim()
            ?: throw IllegalStateException("empty version output")
    }

    suspend fun analyze(
        url: String,
        noPlaylist: Boolean = false,
        cookiesPath: String? = null,
    ): Result<AnalysisResult> {
        if (!ensureReady()) {
            val detail = (_state.value as? EngineState.Failed)?.detail ?: "engine not ready"
            return Result.failure(AnalysisException(ErrorCode.ENGINE_INIT, detail))
        }
        return runExecution {
            val fast = analyzeOnce(url, noPlaylist, cookiesPath, AnalyzeTuning.YOUTUBE_EXTRACTOR_ARGS)
            if (fast.isSuccess) {
                if (!AnalyzeTuning.shouldRetryDefault(fast.getOrThrow().info, null)) return@runExecution fast
            } else {
                val error = fast.exceptionOrNull() as? AnalysisException
                if (!AnalyzeTuning.shouldRetryDefault(null, error)) return@runExecution fast
            }
            analyzeOnce(url, noPlaylist, cookiesPath, extractorArgs = null)
        }
    }

    private suspend fun analyzeOnce(
        url: String,
        noPlaylist: Boolean,
        cookiesPath: String?,
        extractorArgs: String?,
    ): Result<AnalysisResult> {
        val processId = "analyze-${UUID.randomUUID()}"
        val builder = StringBuilder()
        val request = YoutubeDLRequest(url).apply {
            addOption("--ignore-config")
            if (!cookiesPath.isNullOrBlank()) addOption("--cookies", cookiesPath)
            if (!extractorArgs.isNullOrBlank()) addOption("--extractor-args", extractorArgs)
            if (noPlaylist) addOption("--no-playlist")
            addOption("--flat-playlist")
            addOption("--playlist-end", ANALYZE_PLAYLIST_LIMIT)
            addOption("--skip-download")
            addOption("-J")
        }
        val timedOut = AtomicBoolean(false)
        try {
            coroutineScope {
                val timer = launch(Dispatchers.Default) {
                    delay(ANALYZE_TIMEOUT_MS)
                    timedOut.set(true)
                    runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
                }
                try {
                    withContext(Dispatchers.IO) {
                        YoutubeDL.getInstance().execute(request, processId) { _, _, line ->
                            synchronized(builder) {
                                if (builder.length < MAX_ANALYZE_CHARS) builder.append(line).append('\n')
                            }
                        }
                    }
                } finally {
                    timer.cancel()
                }
            }
        } catch (e: CancellationException) {
            runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
            throw e
        } catch (e: Throwable) {
            if (timedOut.get()) {
                return Result.failure(AnalysisException(ErrorCode.TIMEOUT, "analysis timed out after ${ANALYZE_TIMEOUT_MS / 1000}s"))
            }
            return when (e) {
                is CanceledException -> Result.failure(AnalysisException(ErrorCode.CANCELLED, "analysis cancelled"))
                is YoutubeDLException -> {
                    val detail = describe(e)
                    Result.failure(AnalysisException(ErrorClassifier.classify(detail), detail))
                }
                else -> {
                    val detail = describe(e)
                    Result.failure(AnalysisException(ErrorClassifier.classify(detail), detail))
                }
            }
        }
        if (timedOut.get()) {
            return Result.failure(AnalysisException(ErrorCode.TIMEOUT, "analysis timed out after ${ANALYZE_TIMEOUT_MS / 1000}s"))
        }
        val text = synchronized(builder) { builder.toString().trim() }
        if (text.isEmpty()) {
            return Result.failure(AnalysisException(ErrorCode.PROCESS_FAILED, "yt-dlp returned no data"))
        }
        return try {
            val info = json.decodeFromString(MediaInfo.serializer(), text)
            Result.success(AnalysisResult(info, text))
        } catch (e: Exception) {
            Result.failure(AnalysisException(ErrorCode.PROCESS_FAILED, "Could not parse yt-dlp output: ${e.message}"))
        }
    }

    suspend fun runDownload(request: YoutubeDLRequest, processId: String, onLine: (String) -> Unit): EngineResult {
        if (!ensureReady()) {
            return EngineResult(false, "Engine not ready: " + ((_state.value as? EngineState.Failed)?.detail ?: "unknown"))
        }
        return try {
            runExecution {
                withContext(Dispatchers.IO) {
                    YoutubeDL.getInstance().execute(request, processId) { _, _, line -> onLine(line) }
                }
            }
            EngineResult(true)
        } catch (e: CanceledException) {
            EngineResult(false, "CANCELLED", cancelled = true)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            EngineResult(false, "CANCELLED", cancelled = true)
        } catch (e: YoutubeDLException) {
            val detail = describe(e)
            EngineResult(false, detail.ifBlank { "yt-dlp failed" })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val detail = describe(e)
            EngineResult(false, detail.ifBlank { "yt-dlp failed" })
        }
    }

    fun cancel(processId: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
    }

    suspend fun update(channel: String): UpdateOutcome {
        if (!ensureReady()) {
            return UpdateOutcome.Failed("Engine not ready: " + ((_state.value as? EngineState.Failed)?.detail ?: "unknown"))
        }
        val ch = when (channel.lowercase()) {
            "nightly" -> YoutubeDL.UpdateChannel.NIGHTLY
            "master" -> YoutubeDL.UpdateChannel.MASTER
            else -> YoutubeDL.UpdateChannel.STABLE
        }
        return runUpdate {
        withContext(Dispatchers.IO) {
            val binary = ytdlpBinary
            val backup = File(appContext.cacheDir, "yt-dlp-backup")
            val hadBinary = binary.isFile
            val oldVersion = ytdlpPrefs.getString("dlpVersion", null)
            val oldVersionName = ytdlpPrefs.getString("dlpVersionName", null)
            var backedUp = false
            var updateStarted = false
            try {
                if (hadBinary) {
                    backup.delete()
                    binary.copyTo(backup, overwrite = true)
                    backedUp = true
                }
                updateStarted = true
                val status = YoutubeDL.getInstance().updateYoutubeDL(appContext, ch)
                val newVersion = readVersionOrThrow()
                if (status == YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE) UpdateOutcome.UpToDate(newVersion)
                else UpdateOutcome.Updated(newVersion)
            } catch (e: CancellationException) {
                if (updateStarted) rollback(backup, binary, backedUp, hadBinary, oldVersion, oldVersionName)
                throw e
            } catch (e: Throwable) {
                val detail = describe(e)
                if (!updateStarted) {
                    UpdateOutcome.Failed(detail)
                } else {
                    val prefsChanged = ytdlpPrefs.getString("dlpVersion", null) != oldVersion ||
                        ytdlpPrefs.getString("dlpVersionName", null) != oldVersionName
                    val restored = rollback(backup, binary, backedUp, hadBinary, oldVersion, oldVersionName)
                    if (!restored) {
                        UpdateOutcome.Failed("$detail — rollback failed; reinstall the app if downloads stop working")
                    } else if (prefsChanged) {
                        UpdateOutcome.RolledBack(detail)
                    } else {
                        UpdateOutcome.Failed(detail)
                    }
                }
            } finally {
                backup.delete()
                runCatching { _state.value = EngineState.Ready(readVersionOrThrow()) }
            }
        }
        }
    }

    private fun rollback(
        backup: File, binary: File, backedUp: Boolean, hadBinary: Boolean,
        oldVersion: String?, oldVersionName: String?,
    ): Boolean {
        val binaryRestored = EngineRollback.restore(backup, binary, backedUp, hadBinary) { dir ->
            YoutubeDL.getInstance().init_ytdlp(appContext, dir)
        }
        if (!binaryRestored) return false
        return try {
            val editor = ytdlpPrefs.edit()
            if (oldVersion == null) editor.remove("dlpVersion") else editor.putString("dlpVersion", oldVersion)
            if (oldVersionName == null) editor.remove("dlpVersionName") else editor.putString("dlpVersionName", oldVersionName)
            editor.commit()
            true
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        const val ANALYZE_TIMEOUT_MS = 90_000L
        const val ANALYZE_PLAYLIST_LIMIT = 100
        private const val MAX_ANALYZE_CHARS = 20_000_000
    }
}
