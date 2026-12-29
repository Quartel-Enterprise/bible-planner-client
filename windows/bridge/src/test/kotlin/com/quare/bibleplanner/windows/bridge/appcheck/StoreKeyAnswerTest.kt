package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StoreKeyAnswerTest {
    @Test
    fun `GIVEN the JSON of an answer with a key and one without WHEN decoding THEN gets both with their values`() {
        // Given
        val lines = readContractLines("store-key-answers.jsonl")

        // When
        val answers = lines.map { line -> Json.decodeFromString(StoreKeyAnswer.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                StoreKeyAnswer(
                    id = 3,
                    key = "the.store.key",
                ),
                StoreKeyAnswer(
                    id = 4,
                    key = null,
                ),
            ),
            answers,
        )
    }
}
