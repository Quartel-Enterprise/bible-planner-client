package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class OpenTodayWidgetUseCaseTest {
    private val day = PlanDayLocationModel(
        weekNumber = 3,
        dayNumber = 5,
        readingPlanType = ReadingPlanType.BOOKS,
    )
    private lateinit var openedDays: MutableList<PlanDayLocationModel>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var useCase: OpenTodayWidgetUseCase

    @BeforeTest
    fun setUp() {
        openedDays = mutableListOf()
        trackedEvents = mutableListOf()
        useCase = OpenTodayWidgetUseCase(
            openDayToRead = { openedDay -> openedDays += openedDay },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    @Test
    fun `GIVEN a day to read WHEN tapping the widget THEN opens that day and tracks that it was due`() = runTest {
        // When
        useCase(
            state = TodayReadingState.DUE,
            day = day,
        )

        // Then
        assertEquals(listOf(day), openedDays)
        assertEquals(listOf(clickEvent("due")), trackedEvents)
    }

    @Test
    fun `GIVEN an overdue day WHEN tapping the widget THEN opens that day and tracks that it was late`() = runTest {
        // When
        useCase(
            state = TodayReadingState.LATE,
            day = day,
        )

        // Then
        assertEquals(listOf(day), openedDays)
        assertEquals(listOf(clickEvent("late")), trackedEvents)
    }

    @Test
    fun `GIVEN the reading up to date WHEN tapping the widget THEN only tracks it`() = runTest {
        // When
        useCase(
            state = TodayReadingState.UP_TO_DATE,
            day = null,
        )

        // Then
        assertTrue(openedDays.isEmpty())
        assertEquals(listOf(clickEvent("up_to_date")), trackedEvents)
    }

    @Test
    fun `GIVEN a finished plan WHEN tapping the widget THEN only tracks it`() = runTest {
        // When
        useCase(
            state = TodayReadingState.PLAN_DONE,
            day = null,
        )

        // Then
        assertTrue(openedDays.isEmpty())
        assertEquals(listOf(clickEvent("plan_done")), trackedEvents)
    }

    private fun clickEvent(readingState: String): Pair<String, Map<String, Any>> =
        "today_widget_clicked" to mapOf("reading_state" to readingState)
}
