package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DayStudyStateTest {
    @Test
    fun `GIVEN the study of a day WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = DayStudyState(
            passageLabel = "Genesis 1-3",
            offer = StudyOfferState(
                kind = StudyOfferKind.Locked,
                isPro = false,
                remainingFree = null,
                freeLimit = 3,
            ),
            phase = null,
            failure = StudyFailureState(ConnectionCause.Offline),
            study = DayStudyContentState(
                overview = "An overview",
                chapters = listOf(
                    StudyEntryState(
                        title = "Genesis 1",
                        text = "The creation",
                    ),
                ),
                takeaways = listOf("A takeaway"),
                context = "A context",
                facts = listOf(
                    StudyEntryState(
                        title = "Author",
                        text = "Moses",
                    ),
                ),
                questions = listOf(
                    StudyEntryState(
                        title = "A question",
                        text = "An answer",
                    ),
                ),
            ),
            isOpening = false,
        )

        // When
        val json = Json.encodeToString(DayStudyState.serializer(), state)

        // Then
        assertEquals(readContractLines("day-study-state.json").single(), json)
    }
}
