package com.quare.bibleplanner.core.todayreading.domain.mapper

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TodayReadingStateMapperTest {
    private val day = PlanDayLocationModel(
        weekNumber = 2,
        dayNumber = 3,
        readingPlanType = ReadingPlanType.BOOKS,
    )

    @Test
    fun `GIVEN an overdue day WHEN mapping its state THEN it is late`() {
        // Given
        val reading = due(PlanMode.Behind)

        // When
        val state = reading.toState()

        // Then
        assertEquals(TodayReadingState.LATE, state)
    }

    @Test
    fun `GIVEN the first day of the plan or the one of today WHEN mapping its state THEN it is due`() {
        // Given
        val readings = listOf(PlanMode.New, PlanMode.OnTrack).map(::due)

        // When
        val states = readings.map { reading -> reading.toState() }

        // Then
        assertEquals(listOf(TodayReadingState.DUE, TodayReadingState.DUE), states)
    }

    @Test
    fun `GIVEN the reading of today done or days ahead WHEN mapping its state THEN it is up to date`() {
        // Given
        val readings = listOf(PlanMode.CaughtUp, PlanMode.Ahead).map(::upToDate)

        // When
        val states = readings.map { reading -> reading.toState() }

        // Then
        assertEquals(listOf(TodayReadingState.UP_TO_DATE, TodayReadingState.UP_TO_DATE), states)
    }

    @Test
    fun `GIVEN a finished plan WHEN mapping its state THEN the plan is done`() {
        // Given
        val reading = TodayReadingModel.PlanDone(totalDays = TOTAL_DAYS)

        // When
        val state = reading.toState()

        // Then
        assertEquals(TodayReadingState.PLAN_DONE, state)
    }

    private fun due(mode: PlanMode): TodayReadingModel = TodayReadingModel.Due(
        mode = mode,
        day = day,
        dayIndex = DAY_INDEX,
        totalDays = TOTAL_DAYS,
        passages = emptyList(),
        streakDays = 0,
    )

    private fun upToDate(mode: PlanMode): TodayReadingModel = TodayReadingModel.UpToDate(
        mode = mode,
        nextDay = day,
        nextDayIndex = DAY_INDEX,
        totalDays = TOTAL_DAYS,
        nextPassages = emptyList(),
        streakDays = 0,
    )

    private companion object {
        const val DAY_INDEX = 10
        const val TOTAL_DAYS = 364
    }
}
