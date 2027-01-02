package com.quare.bibleplanner.feature.daystudy.presentation.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class DayStudyGenerationErrorCauseTest {
    @Test
    fun `GIVEN every connection error WHEN mapping THEN has the cause of its own name`() {
        // Given
        val errors = DayStudyGenerationError.entries - DayStudyGenerationError.GENERIC

        // When
        val causes = errors.map { error -> error.toConnectionFailureCause() }

        // Then
        assertEquals(errors.map { error -> ConnectionFailureCause.valueOf(error.name) }, causes)
    }

    @Test
    fun `GIVEN an error of another kind WHEN mapping THEN has no cause`() {
        // Given
        val error = DayStudyGenerationError.GENERIC

        // When
        val cause = error.toConnectionFailureCause()

        // Then
        assertNull(cause)
    }
}
