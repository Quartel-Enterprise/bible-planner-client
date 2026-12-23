package com.quare.bibleplanner.core.watch.presentation.day

import com.quare.bibleplanner.core.books.domain.isChapterRead
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WatchDayPresenter internal constructor(
    private val day: PlanDayLocationModel,
    private val coroutineScope: CoroutineScope,
    private val observeWatchPlan: ObserveWatchPlan,
    private val booksRepository: BooksRepository,
    private val watchSyncRepository: WatchSyncRepository,
    private val updateDayPassageReadStatus: UpdateDayPassageReadStatusUseCase,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchDayUiState>
        field = MutableStateFlow<WatchDayUiState>(WatchDayUiState.Loading)

    val uiAction: SharedFlow<WatchDayUiAction>
        field = MutableSharedFlow<WatchDayUiAction>(extraBufferCapacity = 1)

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
            }.collect { state -> if (state != null) uiState.value = state }
        }
    }

    /*
     * Why: rows tapped one after the other each write the day's row, so each waits for the one before. Whether the day
     * got completed is read from the plan around each mark, since the screen may still show an earlier one as unread.
     */
    private fun togglePassage(row: WatchDayPassageModel) {
        val isRead = !row.passage.isRead
        coroutineScope.launch {
            updateMutex.withLock {
                val wasDayRead = isDayRead()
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
                    if (!wasDayRead && isDayRead()) uiAction.emit(WatchDayUiAction.ShowDayComplete(day))
                }
            }
        }
    }

    private suspend fun isDayRead(): Boolean = observeWatchPlan().first().findDay(day)?.isRead == true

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
            passages = planDay.passages.flatMapIndexed { passageIndex, passage ->
                passage.toRows(
                    passageIndex = passageIndex,
                    book = books.find { book -> book.id == passage.bookId },
                )
            },
            readDays = status.readDays,
            totalDays = status.totalDays,
            lastSyncTimestamp = lastSyncTimestamp,
        )
    }

    private fun PassageModel.toRows(
        passageIndex: Int,
        book: BookDataModel?,
    ): List<WatchDayPassageModel> = if (chapters.isEmpty()) {
        listOf(
            WatchDayPassageModel(
                passageIndex = passageIndex,
                chapterIndex = null,
                passage = this,
            ),
        )
    } else {
        chapters.mapIndexed { chapterIndex, chapter ->
            WatchDayPassageModel(
                passageIndex = passageIndex,
                chapterIndex = chapterIndex,
                passage = copy(
                    chapters = listOf(chapter),
                    isRead = book.isChapterRead(chapter),
                    chapterRanges = chapter.toRangeLabel(),
                ),
            )
        }
    }

    private fun ChapterModel.toRangeLabel(): String = if (startVerse != null && endVerse != null) {
        "$number:$startVerse–$endVerse"
    } else {
        number.toString()
    }

    private companion object {
        const val SOURCE_VALUE = "watch_day"
    }
}
