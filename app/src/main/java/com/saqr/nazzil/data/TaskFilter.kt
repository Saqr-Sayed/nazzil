package com.saqr.nazzil.data

enum class TaskFilter { ALL, ACTIVE, COMPLETED, ATTENTION }

fun filterTasks(tasks: List<DownloadTask>, filter: TaskFilter): List<DownloadTask> = when (filter) {
    TaskFilter.ALL -> tasks
    TaskFilter.ACTIVE -> tasks.filter { it.status == TaskStatus.QUEUED || it.status.isActive }
    TaskFilter.COMPLETED -> tasks.filter { it.status == TaskStatus.COMPLETED }
    TaskFilter.ATTENTION -> tasks.filter { it.status.needsAttention }
}
