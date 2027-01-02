package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.getGlobalDayIndex
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import com.quare.bibleplanner.core.watch.domain.usecase.MarkDayPassage
import com.quare.bibleplanner.core.watch.presentation.trackAutomatically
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
    private val observeSelectedPlan: ObserveSelectedPlan,
    private val booksRepository: BooksRepository,
    private val watchSyncRepository: WatchSyncRepository,
    private val watchDayPassagesMapper: WatchDayPassagesMapper,
    private val markDayPassage: MarkDayPassage,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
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
        event.analytics.trackAutomatically(trackEvent)
        when (event) {
            is WatchDayUiEvent.OnPassageReadToggle -> togglePassage(event.row)
            is WatchDayUiEvent.OnPassageClick -> openReader(event.row)
            WatchDayUiEvent.OnVersionClick -> openVersions()
        }
    }

    private fun observeDay() {
        coroutineScope.launch {
            combine(
                observeSelectedPlan(),
                booksRepository.getBooksFlow(),
                watchSyncRepository.observeLastSyncTimestamp(),
                getSelectedVersionId(),
            ) { plan, books, lastSyncTimestamp, versionId ->
                plan.toUiState(
                    books = books,
                    versionId = versionId,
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
                source = DAY_SOURCE,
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
                AnalyticsParams.SOURCE to DAY_SOURCE,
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

    private fun openVersions() {
        coroutineScope.launch { actionChannel.send(WatchDayUiAction.OpenVersions) }
    }

    private fun SelectedPlanModel.toUiState(
        books: List<BookDataModel>,
        versionId: String,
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
            versionId = versionId,
            lastSyncTimestamp = lastSyncTimestamp,
        )
    }
}
