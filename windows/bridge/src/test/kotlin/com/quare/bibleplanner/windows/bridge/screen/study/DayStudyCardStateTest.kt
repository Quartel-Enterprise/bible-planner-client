package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DayStudyCardStateTest {
    @Test
    fun `GIVEN a card WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = DayStudyCardState(
            offer = StudyOfferState(
                kind = StudyOfferKind.Generate,
                isPro = false,
                remainingFree = 2,
                freeLimit = 3,
            ),
            phase = 1,
            isOpening = true,
        )

        // When
        val json = Json.encodeToString(DayStudyCardState.serializer(), state)

        // Then
        assertEquals(readContractLines("day-study-card-state.json").single(), json)
    }
}
