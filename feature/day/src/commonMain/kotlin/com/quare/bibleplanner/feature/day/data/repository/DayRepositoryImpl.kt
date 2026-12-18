package com.quare.bibleplanner.feature.day.data.repository

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.repository.DayRepository
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.feature.day.data.datasource.DayLocalDataSource
import com.quare.bibleplanner.feature.day.data.mapper.DayEntityToModelMapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class DayRepositoryImpl(
    private val dayLocalDataSource: DayLocalDataSource,
    private val planRepository: PlanRepository,
    private val dayEntityToModelMapper: DayEntityToModelMapper,
) : DayRepository {
    override fun getDayByWeekAndDayFlow(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
    ): Flow<DayModel?> {
        return dayLocalDataSource
            .getDayByWeekAndDayFlow(
                weekNumber = weekNumber,
                dayNumber = dayNumber,
                readingPlanType = readingPlanType.name,
            ).map { entity ->
                val dayModel = getDayModelFromPlans(
                    weekNumber = weekNumber,
                    dayNumber = dayNumber,
                    readingPlanType = readingPlanType,
                ) ?: return@map null
                dayEntityToModelMapper.map(entity, dayModel)
            }
    }

    override suspend fun getDayByWeekAndDay(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
    ): DayModel? {
        val dayModel = getDayModelFromPlans(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
        ) ?: return null
        val entity = dayLocalDataSource.getDayByWeekAndDay(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType.name,
        )
        return dayEntityToModelMapper.map(entity, dayModel)
    }

    override fun getReadTimestampsFlow(): Flow<Map<PlanDayLocationModel, Long>> = dayLocalDataSource
        .getDaysWithReadTimestampFlow()
        .map { entities ->
            entities
                .mapNotNull { entity ->
                    val readTimestamp = entity.readTimestamp ?: return@mapNotNull null
                    // Why: synced rows come unchecked, and a newer app may have a plan this one doesn't know.
                    val readingPlanType = ReadingPlanType.entries.find { it.name == entity.readingPlanType }
                        ?: return@mapNotNull null
                    PlanDayLocationModel(
                        weekNumber = entity.weekNumber,
                        dayNumber = entity.dayNumber,
                        readingPlanType = readingPlanType,
                    ) to readTimestamp
                }.toMap()
            // Why: Room emits on every write to the table, notes and sync flags included.
        }.distinctUntilChanged()

    override suspend fun updateDayReadStatus(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
        isRead: Boolean,
        readTimestamp: Long?,
    ) {
        dayLocalDataSource.updateDayReadStatus(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType.name,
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
        dayLocalDataSource.updateDayNotes(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType.name,
            notes = notes,
        )
    }

    override suspend fun getDaysWithNotesCount(): Int = dayLocalDataSource.getDaysWithNotesCount()

    private suspend fun getDayModelFromPlans(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: ReadingPlanType,
    ): DayModel? {
        val plans = planRepository.getPlans(readingPlanType)
        val week = plans.find { it.number == weekNumber } ?: return null
        return week.days.find { it.number == dayNumber }
    }
}
