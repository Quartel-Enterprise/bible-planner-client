package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BackgroundStudiesStateTest {
    @Test
    fun `GIVEN a study being generated and a ready one WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = BackgroundStudiesState(
            studies = listOf(
                BackgroundStudyState(
                    key = "a",
                    reading = "Genesis 1-3",
                    phase = 2,
                    isReady = false,
                ),
                BackgroundStudyState(
                    key = "b",
                    reading = "Genesis 4-6",
                    phase = 0,
                    isReady = true,
                ),
            ),
        )

        // When
        val json = Json.encodeToString(BackgroundStudiesState.serializer(), state)

        // Then
        assertEquals(readContractLines("background-studies-state.json").single(), json)
    }
}
