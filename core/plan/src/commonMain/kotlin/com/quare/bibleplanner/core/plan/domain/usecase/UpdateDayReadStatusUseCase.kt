package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.UpdatePassageReadStatusUseCase
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import kotlinx.coroutines.flow.first

class UpdateDayReadStatusUseCase(
    private val dayRepository: DayRepository,
    private val updatePassageReadStatus: UpdatePassageReadStatusUseCase,
    private val getPlansByWeekUseCase: GetPlansByWeekUseCase,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val trackReadingCompletionEvents: TrackReadingCompletionEventsUseCase,
) {
    suspend operator fun invoke(
        weekNumber: Int,
        dayNumber: Int,
        isRead: Boolean,
        readingPlanType: ReadingPlanType,
    ) {
        val plansModel = getPlansByWeekUseCase().first()
        val weeks = when (readingPlanType) {
            ReadingPlanType.CHRONOLOGICAL -> plansModel.chronologicalOrder
            ReadingPlanType.BOOKS -> plansModel.booksOrder
        }
        val week = weeks.find { it.number == weekNumber } ?: return
        val day = week.days.find { it.number == dayNumber } ?: return

        /*
         * Why: a repeated mark (a watch's Tile showing an old state) keeps the date the day was read on, and an unread
         * one would erase the verses already read of an unfinished day.
         */
        if (day.isRead == isRead) return

        updatePassageReadStatus(
            passages = day.passages,
            isRead = isRead,
        )

        val readTimestamp = if (isRead) {
            currentTimestampProvider.getCurrentTimestamp()
        } else {
            null
        }
        dayRepository.updateDayReadStatus(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
            isRead = isRead,
            readTimestamp = readTimestamp,
        )

        if (isRead) {
            trackReadingCompletionEvents(
                before = plansModel,
                after = getPlansByWeekUseCase().first(),
                readingPlanType = readingPlanType,
                weekNumber = weekNumber,
            )
        }
    }
}
