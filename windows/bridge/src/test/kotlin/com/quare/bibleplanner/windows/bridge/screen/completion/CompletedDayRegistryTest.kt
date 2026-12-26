package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class CompletedDayRegistryTest {
    private val registry = CompletedDayRegistry()
    private val day = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = 2,
        readingPlanType = ReadingPlanType.BOOKS,
    )

    @Test
    fun `GIVEN days that differ in one value each WHEN getting their ids THEN each has its own that opens it`() {
        // Given
        val days = listOf(
            day,
            day.copy(weekNumber = 2),
            day.copy(dayNumber = 3),
            day.copy(readingPlanType = ReadingPlanType.CHRONOLOGICAL),
        )

        // When
        val ids = days.map(registry::getId)

        // Then
        assertEquals(4, ids.distinct().size)
        assertEquals(days, ids.map(registry::requireDay))
    }

    @Test
    fun `GIVEN a day with an id and another after it WHEN getting its id again THEN it is the same`() {
        // Given
        val firstId = registry.getId(day)
        registry.getId(day.copy(dayNumber = 3))

        // When
        val secondId = registry.getId(day.copy())

        // Then
        assertEquals(firstId, secondId)
    }

    @Test
    fun `GIVEN ids that were never given WHEN requiring their days THEN each is refused`() {
        // Given
        val lastId = registry.getId(day)
        val ids = listOf(lastId + 1, -1, null)

        // When
        val results = ids.map { id -> runCatching { registry.requireDay(id) } }

        // Then
        results.forEach { result -> assertIs<IllegalArgumentException>(result.exceptionOrNull()) }
    }
}
