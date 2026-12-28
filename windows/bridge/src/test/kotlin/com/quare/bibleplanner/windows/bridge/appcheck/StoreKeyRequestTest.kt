package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StoreKeyRequestTest {
    @Test
    fun `GIVEN a request WHEN encoding THEN writes the line the app reads`() {
        // Given
        val request = StoreKeyRequest(
            id = 3,
            ticket = "the.store.ticket",
        )

        // When
        val line = Json.encodeToString(StoreKeyRequest.serializer(), request)

        // Then
        assertEquals(readContractLines("store-key-requests.jsonl"), listOf(line))
    }
}
