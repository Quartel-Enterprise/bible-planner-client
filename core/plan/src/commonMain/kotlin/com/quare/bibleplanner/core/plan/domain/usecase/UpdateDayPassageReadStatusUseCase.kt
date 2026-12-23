package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.books.domain.isChapterRead
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.UpdatePassageReadStatusUseCase
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import kotlinx.coroutines.flow.first

class UpdateDayPassageReadStatusUseCase(
    private val dayRepository: DayRepository,
    private val booksRepository: BooksRepository,
    private val updatePassageReadStatus: UpdatePassageReadStatusUseCase,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    // Why: a null chapterIndex is the whole passage, which may be a book with no chapters listed.
    suspend operator fun invoke(
        weekNumber: Int,
        dayNumber: Int,
        passageIndex: Int,
        chapterIndex: Int?,
        isRead: Boolean,
        readingPlanType: ReadingPlanType,
    ): Result<Unit> {
        val errorResult = Result.failure<Unit>(IllegalStateException())
        val day = findDay(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
        ) ?: return errorResult
        val passage = day.passages.getOrNull(passageIndex) ?: return errorResult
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

        val updatedDay = findDay(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
        ) ?: return errorResult
        dayRepository.updateDayReadStatus(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
            isRead = updatedDay.isRead,
            readTimestamp = if (updatedDay.isRead) currentTimestampProvider.getCurrentTimestamp() else null,
        )
        return Result.success(Unit)
    }

    private suspend fun findDay(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
    ): DayModel? = getPlansByWeek(readingPlanType)
        .first()
        .find { week -> week.number == weekNumber }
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
