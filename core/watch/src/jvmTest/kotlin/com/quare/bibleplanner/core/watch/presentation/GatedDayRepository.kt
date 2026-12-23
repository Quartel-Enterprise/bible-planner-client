package com.quare.bibleplanner.core.watch.presentation

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

// Holds the save of a day while the gate is closed, for what happens before it ends, or makes it fail.
internal class GatedDayRepository(
    private val dayRepository: DayRepository,
    private val isGateOpen: MutableStateFlow<Boolean>,
    private val isFailing: () -> Boolean,
) : DayRepository by dayRepository {
    override suspend fun updateDayReadStatus(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
        isRead: Boolean,
        readTimestamp: Long?,
    ) {
        isGateOpen.first { isOpen -> isOpen }
        check(!isFailing()) { "The database is full" }
        dayRepository.updateDayReadStatus(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
            isRead = isRead,
            readTimestamp = readTimestamp,
        )
    }
}
