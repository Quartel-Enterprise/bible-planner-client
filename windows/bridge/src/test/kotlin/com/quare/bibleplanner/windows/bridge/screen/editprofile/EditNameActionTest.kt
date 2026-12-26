package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EditNameActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf<EditNameAction>(
            EditNameAction.Saved,
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(EditNameAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("edit-name-actions.jsonl"), lines)
    }
}
