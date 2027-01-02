package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Why: one watch for each failure on screen, which only the app knows, each waiting on its own.
internal class FixWatches(
    private val observeConnectionFixed: ObserveConnectionFixed,
    private val scope: CoroutineScope,
    private val onFixed: (watch: Int) -> Unit,
) {
    private val jobs = mutableMapOf<Int, Job>()

    fun start(event: ConnectionEvent.Watch) {
        stop(event.watch)
        jobs[event.watch] = scope.launch {
            observeConnectionFixed(
                cause = event.cause.toShared(),
                isRetryCostly = event.isCostly,
            ).collect { onFixed(event.watch) }
        }
    }

    fun stop(watch: Int) {
        jobs.remove(watch)?.cancel()
    }
}
