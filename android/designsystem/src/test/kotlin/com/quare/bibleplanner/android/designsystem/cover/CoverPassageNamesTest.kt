package com.quare.bibleplanner.android.designsystem.cover

import kotlin.test.Test
import kotlin.test.assertEquals

internal class CoverPassageNamesTest {
    @Test
    fun `GIVEN two references WHEN naming them THEN only the first one says the book`() {
        // Given
        val references = listOf("1:1", "2:2")

        // When
        val names = createCoverPassageNames(
            bookName = "Ruth",
            references = references,
        )

        // Then
        assertEquals(listOf("Ruth 1:1", "2:2"), names)
    }
}
