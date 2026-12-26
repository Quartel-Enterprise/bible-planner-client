package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseNoteStateTest {
    @Test
    fun `GIVEN a note WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = VerseNoteState(
            bookId = "GEN",
            chapterNumber = 2,
            verseNumbers = "4-5",
            quote = "A verse",
            isPhraseQuote = true,
            text = "A note",
            isSaveEnabled = true,
            isExisting = true,
            isConfirmingDelete = false,
        )

        // When
        val json = Json.encodeToString(VerseNoteState.serializer(), state)

        // Then
        assertEquals(readContractLines("verse-note-state.json").single(), json)
    }
}
