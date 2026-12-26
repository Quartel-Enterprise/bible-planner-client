package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StudySuggestionStateTest {
    @Test
    fun `GIVEN a suggestion that syncs WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = StudySuggestionState(
            isEnabled = true,
            mode = StudySuggestionMode.BANNER,
            isSyncOn = true,
        )

        // When
        val json = Json.encodeToString(StudySuggestionState.serializer(), state)

        // Then
        assertEquals(readContractLines("study-suggestion-state.json").single(), json)
    }
}
