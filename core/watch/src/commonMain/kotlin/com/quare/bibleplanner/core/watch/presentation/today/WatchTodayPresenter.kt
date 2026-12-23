package com.quare.bibleplanner.core.watch.presentation.today

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import com.quare.bibleplanner.core.watch.domain.usecase.IsWatchListeningActive
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveQueuedMarks
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class WatchTodayPresenter internal constructor(
    private val coroutineScope: CoroutineScope,
    private val observeWatchPlan: ObserveWatchPlan,
    private val observeQueuedMarks: ObserveQueuedMarks,
    private val updateDayReadStatus: UpdateDayReadStatusUseCase,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val openOnPhone: OpenOnPhone,
    private val isWatchListeningActive: IsWatchListeningActive,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchTodayUiState>
        field = MutableStateFlow<WatchTodayUiState>(WatchTodayUiState.Loading)

    val uiAction: SharedFlow<WatchTodayUiAction>
        field = MutableSharedFlow<WatchTodayUiAction>(extraBufferCapacity = 1)

    private var markJob: Job? = null

    init {
        observeToday()
    }

    fun onEvent(event: WatchTodayUiEvent) {
        when (event) {
            WatchTodayUiEvent.OnMarkAsReadClick -> markAsRead()

            WatchTodayUiEvent.OnDayClick -> openFromToday(
                day = (uiState.value as? WatchTodayUiState.Reading)?.day,
                eventName = AnalyticsEventNames.DAY_CARD_CLICKED,
                toAction = WatchTodayUiAction::OpenDay,
            )

            WatchTodayUiEvent.OnReadClick -> openFromToday(
                day = (uiState.value as? WatchTodayUiState.Reading)?.day,
                eventName = AnalyticsEventNames.PLAN_RESUME_READING_CLICKED,
                toAction = WatchTodayUiAction::OpenReader,
            )

            WatchTodayUiEvent.OnListenClick -> openListening()

            WatchTodayUiEvent.OnReadAheadClick -> openFromToday(
                day = (uiState.value as? WatchTodayUiState.UpToDate)?.nextDay,
                eventName = AnalyticsEventNames.PLAN_RESUME_READING_CLICKED,
                toAction = WatchTodayUiAction::OpenDay,
            )

            WatchTodayUiEvent.OnOpenOnPhoneClick -> openPlansOnPhone()
        }
    }

    private fun observeToday() {
        coroutineScope.launch {
            combine(
                observeWatchPlan(),
                observeQueuedMarks(),
            ) { plan, queuedMarks ->
                plan.toUiState(queuedMarks)
            }.collect { state -> uiState.value = state }
        }
    }

    private fun openFromToday(
        day: PlanDayLocationModel?,
        eventName: String,
        toAction: (PlanDayLocationModel) -> WatchTodayUiAction,
    ) {
        if (day == null) return
        trackEvent(
            name = eventName,
            params = mapOf(
                AnalyticsParams.WEEK_NUMBER to day.weekNumber,
                AnalyticsParams.DAY_NUMBER to day.dayNumber,
                AnalyticsParams.SOURCE to SOURCE_VALUE,
            ),
        )
        coroutineScope.launch { uiAction.emit(toAction(day)) }
    }

    private fun openListening() {
        val day = (uiState.value as? WatchTodayUiState.Reading)?.day ?: return
        val isActive = isWatchListeningActive(
            day = day,
            chapter = null,
        )
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_ENTRY_CLICKED,
            params = mapOf(
                AnalyticsParams.SOURCE to SOURCE_VALUE,
                AnalyticsParams.IS_ACTIVE to isActive,
            ),
        )
        coroutineScope.launch { uiAction.emit(WatchTodayUiAction.OpenListening(day)) }
    }

    private fun openPlansOnPhone() {
        trackEvent(
            name = AnalyticsEventNames.OPEN_ON_PHONE_CLICKED,
            params = mapOf(AnalyticsParams.DESTINATION to PhoneDestination.PLANS.analyticsValue),
        )
        coroutineScope.launch {
            uiAction.emit(WatchTodayUiAction.ShowOpenOnPhoneResult(isOpened = openOnPhone(PhoneDestination.PLANS)))
        }
    }

    // Why: a second tap before the plan is read again would mark the same day twice.
    private fun markAsRead() {
        val day = (uiState.value as? WatchTodayUiState.Reading)?.day ?: return
        if (markJob?.isActive == true) return
        trackMark(day)
        markJob = coroutineScope.launch {
            updateDayReadStatus(
                weekNumber = day.weekNumber,
                dayNumber = day.dayNumber,
                isRead = true,
                readingPlanType = day.readingPlanType,
            )
            scheduleWatchSync()
            uiAction.emit(WatchTodayUiAction.ShowDayComplete(day))
        }
    }

    private fun trackMark(day: PlanDayLocationModel) {
        trackEvent(
            name = AnalyticsEventNames.DAY_READ_TOGGLED,
            params = mapOf(
                AnalyticsParams.PLAN_TYPE to day.readingPlanType.toAnalyticsValue(),
                AnalyticsParams.WEEK_NUMBER to day.weekNumber,
                AnalyticsParams.DAY_NUMBER to day.dayNumber,
                AnalyticsParams.IS_READ to true,
                AnalyticsParams.SOURCE to SOURCE_VALUE,
            ),
        )
    }

    private fun WatchPlanModel.toUiState(queuedMarks: Int?): WatchTodayUiState {
        val nextDay = status.nextDay ?: return WatchTodayUiState.PlanDone(
            totalDays = status.totalDays,
            queuedMarks = queuedMarks,
        )
        val location = nextDay.toLocation(readingPlanType)
        return if (status.mode == PlanMode.CaughtUp || status.mode == PlanMode.Ahead) {
            WatchTodayUiState.UpToDate(
                mode = status.mode,
                nextDay = location,
                nextDayIndex = nextDay.globalIndex,
                nextPassages = nextDay.passages,
                streakDays = status.shownStreakDays,
                queuedMarks = queuedMarks,
            )
        } else {
            WatchTodayUiState.Reading(
                mode = status.mode,
                day = location,
                dayIndex = nextDay.globalIndex,
                totalDays = status.totalDays,
                passages = nextDay.passages,
                queuedMarks = queuedMarks,
            )
        }
    }

    private fun PlanDayRef.toLocation(readingPlanType: ReadingPlanType): PlanDayLocationModel = PlanDayLocationModel(
        weekNumber = weekNumber,
        dayNumber = dayNumber,
        readingPlanType = readingPlanType,
    )

    private companion object {
        const val SOURCE_VALUE = "watch_today"
    }
}
