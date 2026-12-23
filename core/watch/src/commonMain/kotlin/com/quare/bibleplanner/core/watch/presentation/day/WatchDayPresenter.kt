package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.getGlobalDayIndex
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayPassageReadStatusUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WatchDayPresenter internal constructor(
    private val day: PlanDayLocationModel,
    private val coroutineScope: CoroutineScope,
    private val observeWatchPlan: ObserveWatchPlan,
    private val booksRepository: BooksRepository,
    private val watchSyncRepository: WatchSyncRepository,
    private val watchDayPassagesMapper: WatchDayPassagesMapper,
    private val updateDayPassageReadStatus: UpdateDayPassageReadStatusUseCase,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchDayUiState>
        field = MutableStateFlow<WatchDayUiState>(WatchDayUiState.Loading)

    // Why: the plan may change while Day complete covers this screen, which then closes once it is back.
    private val actionChannel = Channel<WatchDayUiAction>(Channel.BUFFERED)
    val uiAction: Flow<WatchDayUiAction> = actionChannel.receiveAsFlow()

    private val updateMutex = Mutex()

    init {
        observeDay()
    }

    fun onEvent(event: WatchDayUiEvent) {
        when (event) {
            is WatchDayUiEvent.OnPassageReadToggle -> togglePassage(event.row)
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

    /*
     * Why: rows tapped one after the other each write the day's row, so each waits for the one before. Whether the day
     * got completed is read from the plan around each mark, since the screen may still show an earlier one as unread;
     * for the same reason, a second tap on a row that asks for what the first one already did is dropped.
     */
    private fun togglePassage(row: WatchDayPassageModel) {
        val isRead = !row.passage.isRead
        coroutineScope.launch {
            updateMutex.withLock {
                val planDay = findPlanDay()
                if (planDay?.findRow(row)?.passage?.isRead == isRead) return@withLock
                val wasDayRead = planDay?.isRead == true
                updateDayPassageReadStatus(
                    weekNumber = day.weekNumber,
                    dayNumber = day.dayNumber,
                    passageIndex = row.passageIndex,
                    chapterIndex = row.chapterIndex,
                    isRead = isRead,
                    readingPlanType = day.readingPlanType,
                ).onSuccess {
                    trackToggle(
                        row = row,
                        isRead = isRead,
                    )
                    scheduleWatchSync()
                    if (!wasDayRead && findPlanDay()?.isRead == true) {
                        actionChannel.send(WatchDayUiAction.ShowDayComplete(day))
                    }
                }
            }
        }
    }

    private suspend fun findPlanDay(): DayModel? = observeWatchPlan().first().findDay(day)

    private suspend fun DayModel.findRow(row: WatchDayPassageModel): WatchDayPassageModel? = watchDayPassagesMapper
        .map(
            planDay = this,
            books = booksRepository.getBooksFlow().first(),
        ).find { currentRow ->
            currentRow.passageIndex == row.passageIndex && currentRow.chapterIndex == row.chapterIndex
        }

    private fun trackToggle(
        row: WatchDayPassageModel,
        isRead: Boolean,
    ) {
        val bookId = row.passage.bookId.name
            .lowercase()
        val chapterNumber = row.passage.chapters
            .singleOrNull()
            ?.number
        if (row.chapterIndex == null || chapterNumber == null) {
            trackEvent(
                name = AnalyticsEventNames.BOOK_READ_TOGGLED,
                params = mapOf(
                    AnalyticsParams.BOOK_ID to bookId,
                    AnalyticsParams.IS_READ to isRead,
                    AnalyticsParams.SOURCE to SOURCE_VALUE,
                ),
            )
        } else {
            trackEvent(
                name = AnalyticsEventNames.CHAPTER_READ_TOGGLED,
                params = mapOf(
                    AnalyticsParams.PLAN_TYPE to day.readingPlanType.toAnalyticsValue(),
                    AnalyticsParams.WEEK_NUMBER to day.weekNumber,
                    AnalyticsParams.DAY_NUMBER to day.dayNumber,
                    AnalyticsParams.BOOK_ID to bookId,
                    AnalyticsParams.CHAPTER_NUMBER to chapterNumber,
                    AnalyticsParams.IS_READ to isRead,
                    AnalyticsParams.SOURCE to SOURCE_VALUE,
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
