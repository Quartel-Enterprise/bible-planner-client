package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.books.domain.isChapterRead
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.UpdatePassageReadStatusUseCase
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import com.quare.bibleplanner.core.plan.domain.weeksFor
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class UpdateDayPassageReadStatusUseCase(
    private val dayRepository: DayRepository,
    private val booksRepository: BooksRepository,
    private val updatePassageReadStatus: UpdatePassageReadStatusUseCase,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val trackReadingCompletionEvents: TrackReadingCompletionEventsUseCase,
    private val updateLock: ReadStatusUpdateLock,
) {
    // Why: a passage that is a whole book lists no chapters, so without a chapterIndex the passage is marked as a whole.
    suspend operator fun invoke(
        weekNumber: Int,
        dayNumber: Int,
        passageIndex: Int,
        chapterIndex: Int?,
        isRead: Boolean,
        readingPlanType: ReadingPlanType,
    ): Result<Unit> = withContext(NonCancellable) {
        // Why: the screen may close right after the tap, which must not lose the mark or save the passage without the day.
        updatePassage(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            passageIndex = passageIndex,
            chapterIndex = chapterIndex,
            isRead = isRead,
            readingPlanType = readingPlanType,
        )
    }

    private suspend fun updatePassage(
        weekNumber: Int,
        dayNumber: Int,
        passageIndex: Int,
        chapterIndex: Int?,
        isRead: Boolean,
        readingPlanType: ReadingPlanType,
    ): Result<Unit> = updateLock.mutex.withLock {
        val errorResult = Result.failure<Unit>(IllegalStateException())
        val plansBefore = getPlansByWeek().first()
        val passage = plansBefore
            .weeksFor(readingPlanType)
            .findDay(
                weekNumber = weekNumber,
                dayNumber = dayNumber,
            )?.passages
            ?.getOrNull(passageIndex)
            ?: return errorResult
        val passageToUpdate = if (chapterIndex == null) {
            passage
        } else {
            passage.toSingleChapterOrNull(chapterIndex) ?: return errorResult
        }
        /*
         * Why: a repeated mark (a watch showing an old state) keeps the date the day was read on, and an unread one
         * would erase the verses already read of an unfinished chapter.
         */
        if (passageToUpdate.isRead == isRead) return Result.success(Unit)

        updatePassageReadStatus(
            passage = passageToUpdate,
            isRead = isRead,
        )

        val plansAfter = getPlansByWeek().first()
        val updatedDay = plansAfter
            .weeksFor(readingPlanType)
            .findDay(
                weekNumber = weekNumber,
                dayNumber = dayNumber,
            ) ?: return errorResult
        dayRepository.updateDayReadStatus(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
            isRead = updatedDay.isRead,
            readTimestamp = if (updatedDay.isRead) currentTimestampProvider.getCurrentTimestamp() else null,
        )
        if (isRead) {
            trackReadingCompletionEvents(
                before = plansBefore,
                after = plansAfter,
                readingPlanType = readingPlanType,
                weekNumber = weekNumber,
            )
        }
        Result.success(Unit)
    }

    private fun List<WeekPlanModel>.findDay(
        weekNumber: Int,
        dayNumber: Int,
    ): DayModel? = find { week -> week.number == weekNumber }
        ?.days
        ?.find { day -> day.number == dayNumber }

    private suspend fun PassageModel.toSingleChapterOrNull(chapterIndex: Int): PassageModel? = chapters
        .getOrNull(chapterIndex)
        ?.let { chapter ->
            copy(
                chapters = listOf(chapter),
                isRead = booksRepository
                    .getBookByIdFlow(bookId)
                    .first()
                    .isChapterRead(chapter),
            )
        }
}
