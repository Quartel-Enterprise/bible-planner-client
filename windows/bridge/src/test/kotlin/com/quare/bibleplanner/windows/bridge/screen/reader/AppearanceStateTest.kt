package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiState
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AppearanceStateTest {
    // Why: from the mapper, so a font or a size added to the shared code can't leave the app's JSON behind.
    @Test
    fun `GIVEN the appearance WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ReaderMapper(getDayId = { 0 }).mapAppearance(
            ReaderAppearanceUiState(
                settings = ReaderSettingsModel(
                    fontSizeSp = 17.5f,
                    font = ReaderFont.LORA,
                    isRulerEnabled = false,
                    rulerLines = 1,
                    isFocusedVerseEnabled = false,
                    isVerticalReadingEnabled = true,
                    isNoteIconEnabled = true,
                ),
                isFontMenuExpanded = false,
            ),
        )

        // When
        val json = Json.encodeToString(AppearanceState.serializer(), state)

        // Then
        assertEquals(readContractLines("reader-appearance-state.json").single(), json)
    }
}
