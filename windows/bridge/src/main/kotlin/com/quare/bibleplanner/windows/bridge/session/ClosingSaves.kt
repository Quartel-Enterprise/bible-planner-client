package com.quare.bibleplanner.windows.bridge.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll

/*
 * Why: a closing screen saves what it still holds, such as a note being typed, in the application scope. The process
 * waits for these before it ends, and only for these: that scope also runs work that never completes.
 */
internal class ClosingSaves(
    applicationScope: CoroutineScope,
) {
    private val applicationJob = applicationScope.coroutineContext.job
    private val saves = mutableSetOf<Job>()

    fun track(close: () -> Unit) {
        val earlierJobs = applicationJob.children.toSet()
        try {
            close()
        } finally {
            saves.removeAll(Job::isCompleted)
            saves += applicationJob.children.toSet() - earlierJobs
        }
    }

    suspend fun joinAll() {
        saves.toList().joinAll()
    }
}
