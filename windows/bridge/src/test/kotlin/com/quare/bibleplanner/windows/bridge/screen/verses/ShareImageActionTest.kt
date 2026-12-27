package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ShareImageActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(ShareImageAction.PickPhoto, ShareImageAction.PhotoFailed)

        // When
        val lines = actions.map { action -> Json.encodeToString(ShareImageAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("share-image-actions.jsonl"), lines)
    }
}
