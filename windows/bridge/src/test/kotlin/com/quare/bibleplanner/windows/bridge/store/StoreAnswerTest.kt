package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StoreAnswerTest {
    @Test
    fun `GIVEN the JSON of each answer WHEN decoding THEN gets them with their values`() {
        // Given
        val lines = readContractLines("store-answers.jsonl")

        // When
        val answers = lines.map { line -> Json.decodeFromString(StoreAnswer.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                StoreAnswer.Key(
                    id = 3,
                    key = "the.store.key",
                ),
                StoreAnswer.Key(
                    id = 4,
                    key = null,
                ),
                StoreAnswer.Review(
                    id = 5,
                    wasShown = true,
                ),
                StoreAnswer.CheckForUpdate(
                    id = 6,
                    result = StoreUpdateCheck.Available,
                    version = "2.18.0",
                ),
                StoreAnswer.CheckForUpdate(
                    id = 7,
                    result = StoreUpdateCheck.UpToDate,
                    version = null,
                ),
                StoreAnswer.Update(
                    id = 8,
                    result = StoreUpdateDownload.Downloaded,
                ),
            ),
            answers,
        )
    }
}
