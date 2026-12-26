package com.saqr.nazzil.data

/** Persistence surface used by TaskStore; implemented by AppDatabase and by in-memory test fakes. */
interface TaskDao {
    fun readAll(): List<DownloadTask>
    fun readLog(id: String): String?
    fun insert(task: DownloadTask)
    fun updateFull(task: DownloadTask)
    fun updateProgressRow(
        id: String, progress: Float, speed: Long?, eta: Long?, itemIndex: Int?, itemCount: Int?, updatedAt: Long,
    )
    fun updateLog(id: String, log: String)
    fun delete(id: String)
}
