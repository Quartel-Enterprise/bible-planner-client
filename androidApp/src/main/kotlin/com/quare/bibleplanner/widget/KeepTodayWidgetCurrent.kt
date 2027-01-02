package com.quare.bibleplanner.widget

import android.content.Context
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

/*
 * Why: a reading marked in the app, or brought by a sync, and a new plan, start date, language or theme all show here,
 * while the process is up. Nothing else can change what the widget draws but the date. It costs nothing with no widget.
 */
internal class KeepTodayWidgetCurrent(
    private val context: Context,
    private val coroutineScope: CoroutineScope,
    private val isTodayWidgetPlaced: IsTodayWidgetPlaced,
    private val observeTodayWidgetUiState: ObserveTodayWidgetUiState,
    private val midnightAlarm: TodayWidgetMidnightAlarm,
) {
    private var job: Job? = null

    // Why: asked for as the process starts, so even the questions to the system wait off the main thread.
    @Synchronized
    fun start() {
        if (job?.isActive == true) return
        job = coroutineScope.launch {
            suspendRunCatching { if (isTodayWidgetPlaced()) keepCurrent() }
                .onFailure { throwable -> Logger.e(throwable) { "Failed to keep the widget current" } }
        }
    }

    @Synchronized
    fun stop() {
        midnightAlarm.cancel()
        job?.cancel()
        job = null
    }

    private suspend fun keepCurrent() {
        // Why: each time the process starts, since Android drops the alarms of an app the person force stopped.
        midnightAlarm.set()
        // Why: a sync changes the reading in bursts, and only the last one is worth drawing.
        observeTodayWidgetUiState().conflate().collect { context.updateTodayWidgets() }
    }
}
