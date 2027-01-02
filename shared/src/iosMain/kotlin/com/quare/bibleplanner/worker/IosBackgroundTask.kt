package com.quare.bibleplanner.worker

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid

internal class IosBackgroundTask {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // Why: resuming on every return to the foreground hands back a download already kept running.
    private val keptWork = mutableSetOf<Job>()

    /*
     * Why: iOS suspends the app shortly after it leaves the foreground, and a whole version downloads
     * in seconds, so asking for that extra time is enough to finish one started just before. When it
     * runs out anyway, the task is held until onExpired is done, since the app is suspended right after.
     */
    fun keepAppRunningUntil(
        taskName: String,
        work: Job,
        onExpired: suspend () -> Unit,
    ) {
        scope.launch {
            if (!keptWork.add(work)) return@launch
            val expired = CompletableDeferred<Unit>()
            val task = UIApplication.sharedApplication.beginBackgroundTaskWithName(
                taskName = taskName,
                expirationHandler = { expired.complete(Unit) },
            )
            try {
                val hasExpired = select {
                    work.onJoin { false }
                    expired.onAwait { true }
                }
                if (hasExpired) onExpired()
            } finally {
                if (task != UIBackgroundTaskInvalid) UIApplication.sharedApplication.endBackgroundTask(task)
                keptWork.remove(work)
            }
        }
    }

    /*
     * Why: a button of a Live Activity wakes the app up only until it answers, so a download it resumes has its own time
     * before that. The requests are made on the main thread in the order they were asked for.
     */
    suspend fun awaitRequested() {
        scope.launch {}.join()
    }
}
