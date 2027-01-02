package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.UpdatePassageReadStatusUseCase
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import com.quare.bibleplanner.core.plan.domain.weeksFor
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class UpdateDayReadStatusUseCase(
    private val dayRepository: DayRepository,
    private val updatePassageReadStatus: UpdatePassageReadStatusUseCase,
    private val getPlansByWeekUseCase: GetPlansByWeekUseCase,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val trackReadingCompletionEvents: TrackReadingCompletionEventsUseCase,
    private val updateLock: ReadStatusUpdateLock,
) {
    /*
     * Why: the screen may close right after the tap, which must not lose the mark or save only its passages. False when
     * the day already was that way, so that of two taps at once only one counts as a mark.
     */
    suspend operator fun invoke(
        weekNumber: Int,
        dayNumber: Int,
        isRead: Boolean,
        readingPlanType: ReadingPlanType,
    ): Boolean = withContext(NonCancellable) {
        updateDay(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            isRead = isRead,
            readingPlanType = readingPlanType,
        )
    }

    private suspend fun updateDay(
        weekNumber: Int,
        dayNumber: Int,
        isRead: Boolean,
        readingPlanType: ReadingPlanType,
    ): Boolean {
        updateLock.mutex.withLock {
            val plansModel = getPlansByWeekUseCase().first()
            val week = plansModel.weeksFor(readingPlanType).find { it.number == weekNumber } ?: return false
            val day = week.days.find { it.number == dayNumber } ?: return false

            /*
             * Why: a repeated mark (a watch's Tile showing an old state) keeps the date the day was read on, and an unread
             * one would erase the verses already read of an unfinished day.
             */
            if (day.isRead == isRead) return false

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
            return true
        }
    }
}
