package com.quare.bibleplanner.core.watch.presentation.daycomplete

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.ClassifyDayTimingUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class WatchDayCompletePresenter internal constructor(
    private val day: PlanDayLocationModel,
    private val coroutineScope: CoroutineScope,
    private val observeWatchPlan: ObserveWatchPlan,
    private val classifyDayTiming: ClassifyDayTimingUseCase,
) {
    private val visibleDuration = 3.seconds

    val uiState: StateFlow<WatchDayCompleteUiState>
        field = MutableStateFlow<WatchDayCompleteUiState>(WatchDayCompleteUiState.Loading)

    val uiAction: SharedFlow<WatchDayCompleteUiAction>
        field = MutableSharedFlow<WatchDayCompleteUiAction>(replay = 1)

    init {
        showThenClose()
    }

    private fun showThenClose() {
        coroutineScope.launch {
            val plan = observeWatchPlan().first()
            val completedDay = plan.weeks
                .find { week -> week.number == day.weekNumber }
                ?.days
                ?.find { planDay -> planDay.number == day.dayNumber }
            if (completedDay != null) {
                uiState.value = WatchDayCompleteUiState.Loaded(
                    timing = classifyDayTiming(completedDay.plannedReadDate),
                    passages = completedDay.passages,
                    streakDays = plan.status.shownStreakDays,
                )
                delay(visibleDuration)
            }
            uiAction.emit(WatchDayCompleteUiAction.Close)
        }
    }
}
