package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseSelectionStateTest {
    @Test
    fun `GIVEN a selection WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = VerseSelectionState(
            bookId = "GEN",
            chapterNumber = 2,
            verseNumbers = "4-5",
            verseCount = 2,
            presets = listOf(
                HighlightColorState(
                    key = "yellow",
                    hue = null,
                    saturation = null,
                    lightness = null,
                ),
            ),
            customColors = listOf(
                HighlightColorState(
                    key = "c:200:60",
                    hue = 200,
                    saturation = 80,
                    lightness = 60,
                ),
            ),
            activeColorKey = "yellow",
            isSaved = true,
            hasNote = true,
            phraseQuote = "A phrase",
        )

        // When
        val json = Json.encodeToString(VerseSelectionState.serializer(), state)

        // Then
        assertEquals(readContractLines("verse-selection-state.json").single(), json)
    }
}
