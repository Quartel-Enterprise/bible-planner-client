package com.quare.bibleplanner.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
) {
    private var job: Job? = null

    @Synchronized
    fun start() {
        if (job?.isActive == true || !isTodayWidgetPlaced()) return
        job = coroutineScope.launch {
            suspendRunCatching { observeTodayWidgetUiState().collect { TodayWidget().updateAll(context) } }
                .onFailure { throwable -> Logger.e(throwable) { "Failed to keep the widget current" } }
        }
    }

    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
    }
}
