package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayPassageReadStatusUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/*
 * Why: rows tapped one after the other each write the day's row, so each waits for the one before, and one instance
 * serves every screen. Whether the day got completed is read from the plan around each mark, since the screen may still
 * show an earlier one as unread; for the same reason, a mark that asks for what an earlier one already did is dropped.
 * The screen may close right after the tap, which must not lose the mark.
 */
internal class MarkDayPassageUseCase(
    private val observeWatchPlan: ObserveWatchPlan,
    private val booksRepository: BooksRepository,
    private val watchDayPassagesMapper: WatchDayPassagesMapper,
    private val updateDayPassageReadStatus: UpdateDayPassageReadStatusUseCase,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val trackEvent: TrackEvent,
) : MarkDayPassage {
    private val updateMutex = Mutex()

    override suspend fun invoke(
        day: PlanDayLocationModel,
        row: WatchDayPassageModel,
        isRead: Boolean,
        source: String,
    ): Boolean = withContext(NonCancellable) {
        updateMutex.withLock {
            updateReadStatus(
                day = day,
                row = row,
                isRead = isRead,
                source = source,
            )
        }
    }

    private suspend fun updateReadStatus(
        day: PlanDayLocationModel,
        row: WatchDayPassageModel,
        isRead: Boolean,
        source: String,
    ): Boolean {
        val currentRow = findCurrentRow(
            day = day,
            row = row,
        )
        if (currentRow?.passage?.isRead == isRead) return false
        val wasDayRead = isDayRead(day)
        return updateDayPassageReadStatus(
            weekNumber = day.weekNumber,
            dayNumber = day.dayNumber,
            passageIndex = row.passageIndex,
            chapterIndex = row.chapterIndex,
            isRead = isRead,
            readingPlanType = day.readingPlanType,
        ).fold(
            onSuccess = {
                trackToggle(
                    day = day,
                    row = row,
                    isRead = isRead,
                    source = source,
                )
                scheduleWatchSync()
                !wasDayRead && isDayRead(day)
            },
            onFailure = { false },
        )
    }

    private suspend fun isDayRead(day: PlanDayLocationModel): Boolean =
        observeWatchPlan().first().findDay(day)?.isRead == true

    private suspend fun findCurrentRow(
        day: PlanDayLocationModel,
        row: WatchDayPassageModel,
    ): WatchDayPassageModel? = observeWatchPlan()
        .first()
        .findDay(day)
        ?.let { planDay ->
            watchDayPassagesMapper.map(
                planDay = planDay,
                books = booksRepository.getBooksFlow().first(),
            )
        }?.find { currentRow ->
            currentRow.passageIndex == row.passageIndex && currentRow.chapterIndex == row.chapterIndex
        }

    private fun trackToggle(
        day: PlanDayLocationModel,
        row: WatchDayPassageModel,
        isRead: Boolean,
        source: String,
    ) {
        val bookId = row.passage.bookId.name
            .lowercase()
        if (row.chapterIndex == null) {
            trackEvent(
                name = AnalyticsEventNames.BOOK_READ_TOGGLED,
                params = mapOf(
                    AnalyticsParams.BOOK_ID to bookId,
                    AnalyticsParams.IS_READ to isRead,
                    AnalyticsParams.SOURCE to source,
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
                    AnalyticsParams.CHAPTER_NUMBER to row.chapterNumber,
                    AnalyticsParams.IS_READ to isRead,
                    AnalyticsParams.SOURCE to source,
                ),
            )
        }
    }
}
