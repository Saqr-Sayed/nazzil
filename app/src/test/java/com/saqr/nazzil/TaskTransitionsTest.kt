package com.saqr.nazzil

import com.saqr.nazzil.data.TaskStatus
import com.saqr.nazzil.downloads.TaskTransitions
import com.saqr.nazzil.engine.DownloadPhase
import com.saqr.nazzil.engine.OutputUpdate
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskTransitionsTest {
    private val progress = OutputUpdate(progress = 12f, status = DownloadPhase.DOWNLOADING)
    private val processing = OutputUpdate(status = DownloadPhase.PROCESSING, isPostProcessing = true, finalPath = "/x.mp4")
    private val pathOnly = OutputUpdate(status = DownloadPhase.DOWNLOADING, finalPath = "/x.f137.mp4")

    @Test
    fun downloadingAndPostProcessingSwitchPhases() {
        assertEquals(TaskStatus.DOWNLOADING, TaskTransitions.afterUpdate(TaskStatus.DOWNLOADING, progress))
        assertEquals(TaskStatus.PROCESSING, TaskTransitions.afterUpdate(TaskStatus.DOWNLOADING, processing))
        assertEquals(TaskStatus.DOWNLOADING, TaskTransitions.afterUpdate(TaskStatus.PROCESSING, progress))
        assertEquals(TaskStatus.PROCESSING, TaskTransitions.afterUpdate(TaskStatus.PROCESSING, processing))
        assertEquals(TaskStatus.DOWNLOADING, TaskTransitions.afterUpdate(TaskStatus.DOWNLOADING, pathOnly))
    }

    @Test
    fun pausedTaskNeverLeavesPausedOnLateUpdates() {
        assertEquals(TaskStatus.PAUSED, TaskTransitions.afterUpdate(TaskStatus.PAUSED, progress))
        assertEquals(TaskStatus.PAUSED, TaskTransitions.afterUpdate(TaskStatus.PAUSED, processing))
    }

    @Test
    fun finishedTasksNeverRegress() {
        assertEquals(TaskStatus.COMPLETED, TaskTransitions.afterUpdate(TaskStatus.COMPLETED, processing))
        assertEquals(TaskStatus.FAILED, TaskTransitions.afterUpdate(TaskStatus.FAILED, processing))
    }

    @Test
    fun completedResultWinsOverLatePauseButFailureKeepsPause() {
        assertEquals(TaskStatus.COMPLETED, TaskTransitions.afterResult(TaskStatus.PAUSED, success = true))
        assertEquals(TaskStatus.PAUSED, TaskTransitions.afterResult(TaskStatus.PAUSED, success = false))
    }

    @Test
    fun resultAfterActiveRunBecomesCompletedOrFailed() {
        assertEquals(TaskStatus.COMPLETED, TaskTransitions.afterResult(TaskStatus.DOWNLOADING, success = true))
        assertEquals(TaskStatus.COMPLETED, TaskTransitions.afterResult(TaskStatus.PROCESSING, success = true))
        assertEquals(TaskStatus.FAILED, TaskTransitions.afterResult(TaskStatus.DOWNLOADING, success = false))
        assertEquals(TaskStatus.FAILED, TaskTransitions.afterResult(TaskStatus.PROCESSING, success = false))
    }

    @Test
    fun requeuedTaskIsNotFailedByPreviousAttempt() {
        assertEquals(TaskStatus.QUEUED, TaskTransitions.afterResult(TaskStatus.QUEUED, success = false))
        assertEquals(TaskStatus.COMPLETED, TaskTransitions.afterResult(TaskStatus.QUEUED, success = true))
    }

    @Test
    fun completedTaskIsNotOverwrittenByLateFailure() {
        assertEquals(TaskStatus.COMPLETED, TaskTransitions.afterResult(TaskStatus.COMPLETED, success = false))
        assertEquals(TaskStatus.COMPLETED, TaskTransitions.afterResult(TaskStatus.COMPLETED, success = true))
    }
}
