package com.saqr.nazzil.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.saqr.nazzil.engine.ErrorCode

class AppDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION), TaskDao {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE tasks (
                id TEXT PRIMARY KEY NOT NULL,
                url TEXT NOT NULL,
                title TEXT,
                thumbnail TEXT,
                uploader TEXT,
                duration INTEGER,
                quality_label TEXT,
                status TEXT NOT NULL,
                progress REAL NOT NULL DEFAULT 0,
                speed INTEGER,
                eta INTEGER,
                item_index INTEGER,
                item_count INTEGER,
                error_code TEXT,
                error_detail TEXT,
                output_path TEXT,
                output_dir TEXT,
                file_size INTEGER,
                is_playlist INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                finished_at INTEGER,
                options_json TEXT,
                log TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_tasks_status ON tasks(status)")
        db.execSQL("CREATE INDEX idx_tasks_created ON tasks(created_at)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    override fun readAll(): List<DownloadTask> {
        val result = mutableListOf<DownloadTask>()
        // The log column is loaded on demand; reading it for every task at startup is expensive.
        readableDatabase.rawQuery("SELECT $TASK_COLUMNS FROM tasks", null).use { c ->
            while (c.moveToNext()) {
                result += DownloadTask(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    url = c.getString(c.getColumnIndexOrThrow("url")),
                    title = c.getStringOrNull("title").orEmpty(),
                    thumbnail = c.getStringOrNull("thumbnail"),
                    uploader = c.getStringOrNull("uploader"),
                    durationSeconds = c.getLongOrNull("duration"),
                    qualityLabel = c.getStringOrNull("quality_label").orEmpty(),
                    status = runCatching { TaskStatus.valueOf(c.getString(c.getColumnIndexOrThrow("status"))) }
                        .getOrDefault(TaskStatus.PAUSED),
                    progress = c.getDouble(c.getColumnIndexOrThrow("progress")).toFloat(),
                    speedBytesPerSec = c.getLongOrNull("speed"),
                    etaSeconds = c.getLongOrNull("eta"),
                    itemIndex = c.getIntOrNull("item_index"),
                    itemCount = c.getIntOrNull("item_count"),
                    errorCode = c.getStringOrNull("error_code")?.let { runCatching { ErrorCode.valueOf(it) }.getOrNull() },
                    errorDetail = c.getStringOrNull("error_detail"),
                    outputPath = c.getStringOrNull("output_path"),
                    outputDir = c.getStringOrNull("output_dir"),
                    fileSizeBytes = c.getLongOrNull("file_size"),
                    isPlaylist = c.getInt(c.getColumnIndexOrThrow("is_playlist")) != 0,
                    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                    updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at")),
                    finishedAt = c.getLongOrNull("finished_at"),
                    optionsJson = c.getStringOrNull("options_json").orEmpty(),
                    log = "",
                )
            }
        }
        return result
    }

    override fun readLog(id: String): String? =
        readableDatabase.rawQuery("SELECT log FROM tasks WHERE id = ?", arrayOf(id)).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
        }

    override fun insert(task: DownloadTask) {
        val rowId = writableDatabase.insertWithOnConflict(
            TABLE, null, task.toValues(includeLog = true), SQLiteDatabase.CONFLICT_REPLACE,
        )
        DbResults.inserted(rowId)
    }

    override fun updateFull(task: DownloadTask) {
        // Logs have their own writer (updateLog); state updates must not overwrite an unloaded log with "".
        val rows = writableDatabase.update(TABLE, task.toValues(includeLog = false), "id = ?", arrayOf(task.id))
        DbResults.updated(rows)
    }

    override fun updateProgressRow(
        id: String, progress: Float, speed: Long?, eta: Long?, itemIndex: Int?, itemCount: Int?, updatedAt: Long,
    ) {
        val values = ContentValues().apply {
            put("progress", progress)
            put("speed", speed)
            put("eta", eta)
            put("item_index", itemIndex)
            put("item_count", itemCount)
            put("updated_at", updatedAt)
        }
        writableDatabase.update(
            TABLE, values,
            "id = ? AND status IN (?, ?)",
            arrayOf(id, TaskStatus.DOWNLOADING.name, TaskStatus.PROCESSING.name),
        )
    }

    override fun updateLog(id: String, log: String) {
        val values = ContentValues().apply { put("log", log) }
        writableDatabase.update(TABLE, values, "id = ?", arrayOf(id))
    }

    override fun delete(id: String) {
        writableDatabase.delete(TABLE, "id = ?", arrayOf(id))
    }

    private fun DownloadTask.toValues(includeLog: Boolean): ContentValues = ContentValues().apply {
        put("id", id)
        put("url", url)
        put("title", title)
        put("thumbnail", thumbnail)
        put("uploader", uploader)
        put("duration", durationSeconds)
        put("quality_label", qualityLabel)
        put("status", status.name)
        put("progress", progress)
        put("speed", speedBytesPerSec)
        put("eta", etaSeconds)
        put("item_index", itemIndex)
        put("item_count", itemCount)
        put("error_code", errorCode?.name)
        put("error_detail", errorDetail)
        put("output_path", outputPath)
        put("output_dir", outputDir)
        put("file_size", fileSizeBytes)
        put("is_playlist", if (isPlaylist) 1 else 0)
        put("created_at", createdAt)
        put("updated_at", updatedAt)
        put("finished_at", finishedAt)
        put("options_json", optionsJson)
        if (includeLog) put("log", log)
    }

    private fun android.database.Cursor.getStringOrNull(name: String): String? {
        val i = getColumnIndexOrThrow(name)
        return if (isNull(i)) null else getString(i)
    }

    private fun android.database.Cursor.getLongOrNull(name: String): Long? {
        val i = getColumnIndexOrThrow(name)
        return if (isNull(i)) null else getLong(i)
    }

    private fun android.database.Cursor.getIntOrNull(name: String): Int? {
        val i = getColumnIndexOrThrow(name)
        return if (isNull(i)) null else getInt(i)
    }

    companion object {
        private const val DB_NAME = "nazzil.db"
        private const val DB_VERSION = 1
        private const val TABLE = "tasks"
        private const val TASK_COLUMNS =
            "id, url, title, thumbnail, uploader, duration, quality_label, status, progress, speed, eta, " +
                "item_index, item_count, error_code, error_detail, output_path, output_dir, file_size, " +
                "is_playlist, created_at, updated_at, finished_at, options_json"
    }
}

/** SQLite reports some write failures through return values instead of throwing; surface them to TaskStore. */
internal object DbResults {
    fun inserted(rowId: Long) {
        check(rowId != -1L) { "SQLite insert failed" }
    }

    fun updated(rows: Int) {
        check(rows > 0) { "SQLite update matched no rows" }
    }
}
