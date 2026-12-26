package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ShareVerseStateTest {
    @Test
    fun `GIVEN a passage ready to share WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ShareVerseState(
            reference = "Genesis 2:4",
            isReady = true,
        )

        // When
        val json = Json.encodeToString(ShareVerseState.serializer(), state)

        // Then
        assertEquals(readContractLines("share-verse-state.json").single(), json)
    }
}
