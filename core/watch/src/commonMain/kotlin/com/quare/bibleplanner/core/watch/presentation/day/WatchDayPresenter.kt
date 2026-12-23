package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.getGlobalDayIndex
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import com.quare.bibleplanner.core.watch.domain.usecase.MarkDayPassage
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class WatchDayPresenter internal constructor(
    private val day: PlanDayLocationModel,
    private val coroutineScope: CoroutineScope,
    private val observeWatchPlan: ObserveWatchPlan,
    private val booksRepository: BooksRepository,
    private val watchSyncRepository: WatchSyncRepository,
    private val watchDayPassagesMapper: WatchDayPassagesMapper,
    private val markDayPassage: MarkDayPassage,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchDayUiState>
        field = MutableStateFlow<WatchDayUiState>(WatchDayUiState.Loading)

    // Why: the plan may change while Day complete covers this screen, which then closes once it is back.
    private val actionChannel = Channel<WatchDayUiAction>(Channel.BUFFERED)
    val uiAction: Flow<WatchDayUiAction> = actionChannel.receiveAsFlow()

    init {
        observeDay()
    }

    fun onEvent(event: WatchDayUiEvent) {
        when (event) {
            is WatchDayUiEvent.OnPassageReadToggle -> togglePassage(event.row)
            is WatchDayUiEvent.OnPassageClick -> openReader(event.row)
        }
    }

    private fun observeDay() {
        coroutineScope.launch {
            combine(
                observeWatchPlan(),
                booksRepository.getBooksFlow(),
                watchSyncRepository.observeLastSyncTimestamp(),
            ) { plan, books, lastSyncTimestamp ->
                plan.toUiState(
                    books = books,
                    lastSyncTimestamp = lastSyncTimestamp,
                )
            }.collect { state ->
                // Why: another plan was selected, here or on the phone, and this day would never be drawn again.
                if (state == null) actionChannel.send(WatchDayUiAction.Close) else uiState.value = state
            }
        }
    }

    private fun togglePassage(row: WatchDayPassageModel) {
        coroutineScope.launch {
            val isDayCompleted = markDayPassage(
                day = day,
                row = row,
                isRead = !row.passage.isRead,
                source = SOURCE_VALUE,
            )
            if (isDayCompleted) actionChannel.send(WatchDayUiAction.ShowDayComplete(day))
        }
    }

    // Why: the row may have been marked since it was drawn, so it is found by its place in the day.
    private fun openReader(row: WatchDayPassageModel) {
        val state = uiState.value as? WatchDayUiState.Loaded ?: return
        val rowIndex = state.passages.indexOfFirst { passage ->
            passage.passageIndex == row.passageIndex && passage.chapterIndex == row.chapterIndex
        }
        if (rowIndex < 0) return
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_CLICKED,
            params = mapOf(
                AnalyticsParams.CHAPTER_NUMBER to row.chapterNumber,
                AnalyticsParams.SOURCE to SOURCE_VALUE,
            ),
        )
        coroutineScope.launch {
            actionChannel.send(
                WatchDayUiAction.OpenReader(
                    day = day,
                    rowIndex = rowIndex,
                ),
            )
        }
    }

    private fun WatchPlanModel.toUiState(
        books: List<BookDataModel>,
        lastSyncTimestamp: Long?,
    ): WatchDayUiState? {
        val planDay = findDay(day) ?: return null
        return WatchDayUiState.Loaded(
            dayIndex = getGlobalDayIndex(
                weekNumber = day.weekNumber,
                dayNumber = day.dayNumber,
            ),
            passages = watchDayPassagesMapper.map(
                planDay = planDay,
                books = books,
            ),
            readDays = status.readDays,
            totalDays = status.totalDays,
            lastSyncTimestamp = lastSyncTimestamp,
        )
    }

    private companion object {
        const val SOURCE_VALUE = "watch_day"
    }
}
