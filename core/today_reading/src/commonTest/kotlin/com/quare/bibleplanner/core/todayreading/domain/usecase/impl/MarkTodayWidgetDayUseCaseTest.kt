package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class MarkTodayWidgetDayUseCaseTest {
    private val day = PlanDayLocationModel(
        weekNumber = 3,
        dayNumber = 5,
        readingPlanType = ReadingPlanType.BOOKS,
    )
    private val markedDays = mutableListOf<Pair<PlanDayLocationModel, String>>()
    private var isDataPrepared = false
    private var wasDataPreparedWhenMarking = false
    private lateinit var useCase: MarkTodayWidgetDayUseCase

    @Test
    fun `GIVEN an app never opened WHEN marking the day THEN prepares the books and the start date first`() = runTest {
        // Given
        prepareScenario(isMarked = true)

        // When
        useCase(day)

        // Then
        assertTrue(wasDataPreparedWhenMarking)
    }

    @Test
    fun `GIVEN the day to read WHEN marking it THEN marks it from the home widget and answers true`() = runTest {
        // Given
        prepareScenario(isMarked = true)

        // When
        val isMarked = useCase(day)

        // Then
        assertTrue(isMarked)
        assertEquals(listOf(day to "home_widget"), markedDays)
    }

    @Test
    fun `GIVEN a day that is no longer the one to read WHEN marking it THEN answers false`() = runTest {
        // Given
        prepareScenario(isMarked = false)

        // When
        val isMarked = useCase(day)

        // Then
        assertFalse(isMarked)
    }

    private fun prepareScenario(isMarked: Boolean) {
        useCase = MarkTodayWidgetDayUseCase(
            prepareReadingData = { isDataPrepared = true },
            markDueDayRead = { markedDay, source ->
                wasDataPreparedWhenMarking = isDataPrepared
                markedDays += markedDay to source
                isMarked
            },
        )
    }
}
