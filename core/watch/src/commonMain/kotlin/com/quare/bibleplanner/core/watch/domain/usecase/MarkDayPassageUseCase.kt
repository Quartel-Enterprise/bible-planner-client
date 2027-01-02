package com.quare.bibleplanner.core.watch.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayPassageReadStatusUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.utils.suspendRunCatching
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
    private val observeSelectedPlan: ObserveSelectedPlan,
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
        val planDay = findPlanDay(day)
        if (planDay?.findRow(row)?.passage?.isRead == isRead) return false
        val wasDayRead = planDay?.isRead == true
        return suspendRunCatching {
            updateDayPassageReadStatus(
                weekNumber = day.weekNumber,
                dayNumber = day.dayNumber,
                passageIndex = row.passageIndex,
                chapterIndex = row.chapterIndex,
                isRead = isRead,
                readingPlanType = day.readingPlanType,
            ).getOrThrow()
        }.fold(
            onSuccess = {
                trackToggle(
                    day = day,
                    row = row,
                    isRead = isRead,
                    source = source,
                )
                scheduleWatchSync()
                !wasDayRead && findPlanDay(day)?.isRead == true
            },
            onFailure = { throwable ->
                Logger.e(throwable) { "Failed to mark the passage" }
                false
            },
        )
    }

    private suspend fun findPlanDay(day: PlanDayLocationModel): DayModel? = observeSelectedPlan().first().findDay(day)

    private suspend fun DayModel.findRow(row: WatchDayPassageModel): WatchDayPassageModel? = watchDayPassagesMapper
        .map(
            planDay = this,
            books = booksRepository.getBooksFlow().first(),
        ).find { currentRow ->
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
