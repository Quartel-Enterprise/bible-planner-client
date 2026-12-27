package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorCodeError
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
            lockedColorKeys = listOf("purple"),
            customColors = listOf(
                HighlightColorState(
                    key = "c:200:60",
                    hue = 200,
                    saturation = 80,
                    lightness = 60,
                ),
            ),
            canCreateColors = true,
            picker = ColorPickerState(
                hue = 265,
                saturation = 80,
                lightness = 62,
                lowestLightness = 30,
                highestLightness = 85,
                code = "#12",
                codeError = CustomColorCodeError.NOT_A_CODE,
                canApply = false,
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
