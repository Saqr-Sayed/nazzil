package com.saqr.nazzil.downloads

import com.saqr.nazzil.data.TaskStatus
import com.saqr.nazzil.engine.DownloadPhase
import com.saqr.nazzil.engine.OutputUpdate

/** Pure status rules shared by DownloadService and covered by TaskTransitionsTest. */
object TaskTransitions {
    fun afterUpdate(current: TaskStatus, update: OutputUpdate): TaskStatus {
        if (current == TaskStatus.PAUSED || current == TaskStatus.COMPLETED || current == TaskStatus.FAILED) return current
        return when {
            update.isPostProcessing || update.status == DownloadPhase.PROCESSING -> TaskStatus.PROCESSING
            update.status == DownloadPhase.DOWNLOADING -> TaskStatus.DOWNLOADING
            else -> current
        }
    }

    fun afterResult(current: TaskStatus, success: Boolean): TaskStatus = when {
        current == TaskStatus.COMPLETED -> current
        // A finished file wins over a pause that arrived too late.
        success -> TaskStatus.COMPLETED
        current == TaskStatus.PAUSED -> current
        // A failure from an older attempt must not overwrite a task that was already re-queued for a new attempt.
        current == TaskStatus.QUEUED -> current
        else -> TaskStatus.FAILED
    }
}
