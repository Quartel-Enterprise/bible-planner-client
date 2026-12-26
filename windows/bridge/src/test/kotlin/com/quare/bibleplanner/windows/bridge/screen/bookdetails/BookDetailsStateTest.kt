package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookDetailsStateTest {
    @Test
    fun `GIVEN a loaded book WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = BookDetailsState(
            loaded = LoadedBookDetailsState(
                bookId = "OBA",
                groupKey = "minor_prophets",
                synopsis = "A synopsis",
                chapters = listOf(
                    ChapterState(
                        number = 1,
                        isRead = true,
                    ),
                ),
                progress = 1f,
                readPercentage = 100,
                readChaptersCount = 1,
                areAllChaptersRead = true,
                isFavorite = true,
                isSynopsisExpanded = false,
                isConfirmingUnmarkAll = true,
            ),
        )

        // When
        val json = Json.encodeToString(BookDetailsState.serializer(), state)

        // Then
        assertEquals(readContractLines("book-details-state.json").single(), json)
    }
}
