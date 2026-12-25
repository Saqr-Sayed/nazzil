package com.saqr.nazzil.data

import com.saqr.nazzil.engine.ErrorCode

enum class TaskStatus {
    QUEUED, DOWNLOADING, PROCESSING, COMPLETED, FAILED, PAUSED;

    val isActive: Boolean get() = this == DOWNLOADING || this == PROCESSING
    val needsAttention: Boolean get() = this == FAILED || this == PAUSED
}

data class DownloadTask(
    val id: String,
    val url: String,
    val title: String = "",
    val thumbnail: String? = null,
    val uploader: String? = null,
    val durationSeconds: Long? = null,
    val qualityLabel: String = "",
    val status: TaskStatus = TaskStatus.QUEUED,
    val progress: Float = 0f,
    val speedBytesPerSec: Long? = null,
    val etaSeconds: Long? = null,
    val itemIndex: Int? = null,
    val itemCount: Int? = null,
    val errorCode: ErrorCode? = null,
    val errorDetail: String? = null,
    val outputPath: String? = null,
    val outputDir: String? = null,
    val fileSizeBytes: Long? = null,
    val isPlaylist: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val finishedAt: Long? = null,
    val optionsJson: String = "",
    val log: String = "",
)

object TaskLog {
    const val MAX_CHARS = 200_000

    fun cap(text: String): String =
        if (text.length <= MAX_CHARS) text else text.substring(text.length - MAX_CHARS)
}

object TaskOrdering {
    private val groupOrder = mapOf(
        TaskStatus.DOWNLOADING to 0,
        TaskStatus.PROCESSING to 1,
        TaskStatus.QUEUED to 2,
        TaskStatus.PAUSED to 3,
        TaskStatus.FAILED to 4,
        TaskStatus.COMPLETED to 5,
    )

    fun sort(tasks: List<DownloadTask>): List<DownloadTask> =
        tasks.sortedWith(
            compareBy<DownloadTask> { groupOrder[it.status] ?: 9 }
                .thenByDescending { it.createdAt }
        )
}
