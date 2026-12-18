package com.quare.bibleplanner.feature.readingplan.presentation.mapper

import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.feature.readingplan.domain.usecase.impl.day
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadOverrideMapperTest {
    @Test
    fun `GIVEN read days WHEN unmarking one THEN it loses its reading date and the other keeps it`() {
        // Given
        val weeks = listOf(
            WeekPlanModel(
                number = 1,
                days = (1..2).map { number ->
                    day(
                        number = number,
                        isRead = true,
                        readTimestamp = 5L,
                    )
                },
            ),
        )

        // When
        val days = weeks
            .applyReadOverride(
                weekNumber = 1,
                dayNumber = 1,
                isRead = false,
            ).single()
            .days

        // Then
        assertEquals(listOf(false, true), days.map { it.isRead })
        assertEquals(listOf(null, 5L), days.map { it.readTimestamp })
    }
}
