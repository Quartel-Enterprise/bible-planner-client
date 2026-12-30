package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StoreRequestTest {
    @Test
    fun `GIVEN each request WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val requests = listOf(
            StoreRequest.Key(
                id = 3,
                ticket = "the.store.ticket",
            ),
            StoreRequest.Review(id = 4),
            StoreRequest.CheckForUpdate(id = 5),
            StoreRequest.Update(id = 6),
            StoreRequest.Install(id = 7),
        )

        // When
        val lines = requests.map { request -> Json.encodeToString(StoreRequest.serializer(), request) }

        // Then
        assertEquals(readContractLines("store-requests.jsonl"), lines)
    }
}
