package com.quare.bibleplanner.feature.readingplan.presentation.mapper

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlansModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.feature.readingplan.domain.usecase.impl.day
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadOverrideMapperTest {
    private val readDay = day(
        number = 1,
        isRead = true,
        readTimestamp = 5L,
    )
    private val unreadDay = day(number = 2)

    @Test
    fun `GIVEN a read day WHEN unmarking it THEN only it loses its reading date`() {
        // Given
        val plans = createPlans()

        // When
        val result = plans.applyOverride(
            dayNumber = 1,
            isRead = false,
        )

        // Then
        assertEquals(listOf(false, false), result.booksOrder.getDays().map { it.isRead })
        assertEquals(listOf(null, null), result.booksOrder.getDays().map { it.readTimestamp })
        assertEquals(plans.chronologicalOrder, result.chronologicalOrder)
    }

    @Test
    fun `GIVEN an unread day WHEN marking it as read THEN it is dated now and the other keeps its date`() {
        // Given
        val plans = createPlans()

        // When
        val result = plans.applyOverride(
            dayNumber = 2,
            isRead = true,
        )

        // Then
        assertEquals(listOf<Long?>(5L, NOW), result.booksOrder.getDays().map { it.readTimestamp })
    }

    private fun PlansModel.applyOverride(
        dayNumber: Int,
        isRead: Boolean,
    ): PlansModel = applyReadOverride(
        readingPlanType = ReadingPlanType.BOOKS,
        weekNumber = 1,
        dayNumber = dayNumber,
        isRead = isRead,
        nowMillis = NOW,
    )

    private fun createPlans(): PlansModel {
        val weeks = listOf(
            WeekPlanModel(
                number = 1,
                days = listOf(readDay, unreadDay),
            ),
        )
        return PlansModel(
            chronologicalOrder = weeks,
            booksOrder = weeks,
        )
    }

    private fun List<WeekPlanModel>.getDays(): List<DayModel> = single().days

    private companion object {
        const val NOW = 9L
    }
}
