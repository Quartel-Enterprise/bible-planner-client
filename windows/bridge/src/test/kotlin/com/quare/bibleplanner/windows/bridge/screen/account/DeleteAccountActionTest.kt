package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteAccountActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf<DeleteAccountAction>(
            DeleteAccountAction.Failed,
            DeleteAccountAction.Deleted,
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(DeleteAccountAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("delete-account-actions.jsonl"), lines)
    }
}
