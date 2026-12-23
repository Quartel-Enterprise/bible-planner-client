package com.quare.bibleplanner.feature.connectwatch.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class WatchCodeTest {
    @Test
    fun `GIVEN a full code WHEN pasting another after it THEN the pasted code replaces it`() {
        // Given
        val text = "K7M2QDabc 123"

        // When
        val code = text.toWatchCode(previousCode = "K7M2QD")

        // Then
        assertEquals(
            expected = "ABC123",
            actual = code,
        )
    }

    @Test
    fun `GIVEN a full code WHEN typing a seventh character THEN keeps the code`() {
        // Given
        val text = "K7M2QDA"

        // When
        val code = text.toWatchCode(previousCode = "K7M2QD")

        // Then
        assertEquals(
            expected = "K7M2QD",
            actual = code,
        )
    }
}
