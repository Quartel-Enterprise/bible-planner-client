package com.quare.bibleplanner.core.watch.presentation.today

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.todayreading.domain.mapper.toTodayReading
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.usecase.IsWatchListeningActive
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveQueuedMarks
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class WatchTodayPresenter internal constructor(
    private val coroutineScope: CoroutineScope,
    private val observeSelectedPlan: ObserveSelectedPlan,
    private val observeQueuedMarks: ObserveQueuedMarks,
    private val updateDayReadStatus: UpdateDayReadStatusUseCase,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val openOnPhone: OpenOnPhone,
    private val isWatchListeningActive: IsWatchListeningActive,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchTodayUiState>
        field = MutableStateFlow<WatchTodayUiState>(WatchTodayUiState.Loading)

    // Why: the mark may end with the Episodes page on screen, and Today shows the day completed once it is back.
    private val actionChannel = Channel<WatchTodayUiAction>(Channel.BUFFERED)
    val uiAction: Flow<WatchTodayUiAction> = actionChannel.receiveAsFlow()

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
                destination = null,
                toAction = WatchTodayUiAction::OpenDay,
            )

            WatchTodayUiEvent.OnReadClick -> openFromToday(
                day = (uiState.value as? WatchTodayUiState.Reading)?.day,
                eventName = AnalyticsEventNames.PLAN_RESUME_READING_CLICKED,
                destination = READER_DESTINATION,
                toAction = WatchTodayUiAction::OpenReader,
            )

            WatchTodayUiEvent.OnListenClick -> openListening()

            WatchTodayUiEvent.OnReadAheadClick -> openFromToday(
                day = (uiState.value as? WatchTodayUiState.UpToDate)?.nextDay,
                eventName = AnalyticsEventNames.PLAN_RESUME_READING_CLICKED,
                destination = DAY_DESTINATION,
                toAction = WatchTodayUiAction::OpenDay,
            )

            WatchTodayUiEvent.OnOpenOnPhoneClick -> openPlansOnPhone()
        }
    }

    private fun observeToday() {
        coroutineScope.launch {
            combine(
                observeSelectedPlan(),
                observeQueuedMarks(),
            ) { plan, queuedMarks ->
                plan.toTodayReading().toTodayUiState(queuedMarks)
            }.collect { state -> uiState.value = state }
        }
    }

    private fun openFromToday(
        day: PlanDayLocationModel?,
        eventName: String,
        destination: String?,
        toAction: (PlanDayLocationModel) -> WatchTodayUiAction,
    ) {
        if (day == null) return
        trackEvent(
            name = eventName,
            params = buildMap {
                put(AnalyticsParams.WEEK_NUMBER, day.weekNumber)
                put(AnalyticsParams.DAY_NUMBER, day.dayNumber)
                put(AnalyticsParams.SOURCE, SOURCE_VALUE)
                destination?.let { value -> put(AnalyticsParams.DESTINATION, value) }
            },
        )
        coroutineScope.launch { actionChannel.send(toAction(day)) }
    }

    private fun openListening() {
        val day = (uiState.value as? WatchTodayUiState.Reading)?.day ?: return
        val isActive = isWatchListeningActive(
            day = day,
            segment = null,
        )
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_ENTRY_CLICKED,
            params = mapOf(
                AnalyticsParams.SOURCE to SOURCE_VALUE,
                AnalyticsParams.IS_ACTIVE to isActive,
            ),
        )
        coroutineScope.launch { actionChannel.send(WatchTodayUiAction.OpenListening(day)) }
    }

    private fun openPlansOnPhone() {
        trackEvent(
            name = AnalyticsEventNames.OPEN_ON_PHONE_CLICKED,
            params = mapOf(AnalyticsParams.DESTINATION to PhoneDestination.PLANS.analyticsValue),
        )
        coroutineScope.launch {
            actionChannel.send(WatchTodayUiAction.ShowOpenOnPhoneResult(result = openOnPhone(PhoneDestination.PLANS)))
        }
    }

    // Why: a second tap before the plan is read again would mark the same day twice.
    private fun markAsRead() {
        val day = (uiState.value as? WatchTodayUiState.Reading)?.day ?: return
        if (markJob?.isActive == true) return
        markJob = coroutineScope.launch {
            suspendRunCatching {
                // Why: another device may have just marked it, and the screen is about to show the next day.
                if (observeSelectedPlan().first().findDay(day)?.isRead == true) return@launch
                updateDayReadStatus(
                    weekNumber = day.weekNumber,
                    dayNumber = day.dayNumber,
                    isRead = true,
                    readingPlanType = day.readingPlanType,
                )
            }.onSuccess {
                trackMark(day)
                scheduleWatchSync()
                actionChannel.send(WatchTodayUiAction.ShowDayComplete(day))
            }.onFailure { throwable -> Logger.e(throwable) { "Failed to mark the day as read" } }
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

    private companion object {
        const val SOURCE_VALUE = "watch_today"
        const val READER_DESTINATION = "read"
        const val DAY_DESTINATION = "day"
    }
}
