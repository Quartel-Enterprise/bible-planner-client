package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BooksActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(BooksAction.ScrollToTop)

        // When
        val lines = actions.map { action -> Json.encodeToString(BooksAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("books-actions.jsonl"), lines)
    }
}
