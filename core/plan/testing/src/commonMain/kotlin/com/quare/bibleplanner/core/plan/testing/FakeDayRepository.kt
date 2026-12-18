package com.quare.bibleplanner.core.plan.testing

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeDayRepository(
    private val daysWithNotesCount: Int,
    day: DayModel?,
) : DayRepository {
    val day = MutableStateFlow(day)
    val readTimestamps = MutableStateFlow<Map<PlanDayLocationModel, Long>>(emptyMap())
    val readStatusUpdates = mutableListOf<ReadStatusUpdate>()
    val notesUpdates = mutableListOf<NotesUpdate>()

    override fun getDayByWeekAndDayFlow(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
    ): Flow<DayModel?> = day

    override suspend fun getDayByWeekAndDay(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
    ): DayModel? = day.value

    override fun getReadTimestampsFlow(): Flow<Map<PlanDayLocationModel, Long>> = readTimestamps

    override suspend fun updateDayReadStatus(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
        isRead: Boolean,
        readTimestamp: Long?,
    ) {
        readStatusUpdates += ReadStatusUpdate(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
            isRead = isRead,
            readTimestamp = readTimestamp,
        )
        val location = PlanDayLocationModel(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
        )
        readTimestamps.value = if (readTimestamp == null) {
            readTimestamps.value - location
        } else {
            readTimestamps.value + (location to readTimestamp)
        }
        day.value = day.value?.copy(
            isRead = isRead,
            readTimestamp = readTimestamp,
        )
    }

    override suspend fun updateDayNotes(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
        notes: String?,
    ) {
        notesUpdates += NotesUpdate(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
            notes = notes,
        )
        day.value = day.value?.copy(notes = notes)
    }

    override suspend fun getDaysWithNotesCount(): Int = daysWithNotesCount
}
