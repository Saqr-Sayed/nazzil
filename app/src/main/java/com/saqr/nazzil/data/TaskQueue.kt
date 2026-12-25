package com.saqr.nazzil.data

/** Pure queue selection: FIFO among queued tasks, skipping ids and URLs that are already running. */
object TaskQueue {
    fun nextQueued(
        tasks: List<DownloadTask>,
        excludedIds: Set<String> = emptySet(),
        excludedUrls: Set<String> = emptySet(),
    ): DownloadTask? = tasks
        .filter { it.status == TaskStatus.QUEUED && it.id !in excludedIds && it.url !in excludedUrls }
        .minByOrNull { it.createdAt }
}
