package com.quare.bibleplanner.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TodayWidgetSizeTest {
    @Test
    fun `GIVEN rooms of any size WHEN choosing the layout THEN takes the largest one that fits`() {
        // Given
        val rooms = listOf(
            DpSize(
                width = 60.dp,
                height = 30.dp,
            ),
            DpSize(
                width = 370.dp,
                height = 96.dp,
            ),
            DpSize(
                width = 180.dp,
                height = 400.dp,
            ),
            DpSize(
                width = 370.dp,
                height = 130.dp,
            ),
            DpSize(
                width = 370.dp,
                height = 204.dp,
            ),
        )

        // When
        val sizes = rooms.map(DpSize::toTodayWidgetSize)

        // Then
        assertEquals(
            expected = listOf(
                TodayWidgetSize.STRIP,
                TodayWidgetSize.STRIP,
                TodayWidgetSize.SQUARE,
                TodayWidgetSize.WIDE,
                TodayWidgetSize.LARGE,
            ),
            actual = sizes,
        )
    }
}
