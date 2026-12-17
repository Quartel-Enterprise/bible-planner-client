package com.quare.bibleplanner.core.search.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class NameSortOrderAnalyticsTest {
    @Test
    fun `GIVEN the ascending order WHEN mapping to analytics THEN returns alphabetical_ascending`() {
        // Given
        val sortOrder = NameSortOrder.AlphabeticalAscending

        // When
        val value = sortOrder.toAnalyticsValue()

        // Then
        assertEquals("alphabetical_ascending", value)
    }

    @Test
    fun `GIVEN the descending order WHEN mapping to analytics THEN returns alphabetical_descending`() {
        // Given
        val sortOrder = NameSortOrder.AlphabeticalDescending

        // When
        val value = sortOrder.toAnalyticsValue()

        // Then
        assertEquals("alphabetical_descending", value)
    }
}
