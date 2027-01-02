package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class OpenReminderDayUseCaseTest {
    private val location = PlanDayLocationModel(
        weekNumber = 3,
        dayNumber = 5,
        readingPlanType = ReadingPlanType.BOOKS,
    )
    private lateinit var openedDays: MutableList<PlanDayLocationModel>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var useCase: OpenReminderDayUseCase

    @BeforeTest
    fun setUp() {
        prepareScenario()
    }

    @Test
    fun `GIVEN the day of a reminder WHEN opening it THEN opens that day to read`() = runTest {
        // When
        useCase(location)

        // Then
        assertEquals(listOf(location), openedDays)
    }

    @Test
    fun `GIVEN the day of a reminder WHEN opening it THEN tracks the opened notification`() = runTest {
        // When
        useCase(location)

        // Then
        assertEquals(
            listOf("notification_opened" to mapOf<String, Any>("type" to "reading_reminder")),
            trackedEvents,
        )
    }

    private fun prepareScenario() {
        openedDays = mutableListOf()
        trackedEvents = mutableListOf()
        useCase = OpenReminderDayUseCase(
            openDayToRead = { day -> openedDays += day },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }
}
