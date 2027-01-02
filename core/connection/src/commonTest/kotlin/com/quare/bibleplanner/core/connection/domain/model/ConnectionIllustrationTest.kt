package com.quare.bibleplanner.core.connection.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectionIllustrationTest {
    @Test
    fun `GIVEN every cause WHEN picking its drawing THEN each one has the drawing of its own name`() {
        // Given
        val causes = ConnectionFailureCause.entries

        // When
        val illustrations = causes.map { cause -> cause.toIllustration() }

        // Then
        assertEquals(causes.map { cause -> cause.name }, illustrations.map { illustration -> illustration.name })
    }
}
