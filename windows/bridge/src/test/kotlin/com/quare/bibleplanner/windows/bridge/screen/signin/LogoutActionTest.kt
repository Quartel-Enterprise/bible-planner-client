package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LogoutActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            LogoutAction.Failed,
            LogoutAction.SignedOut,
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(LogoutAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("logout-actions.jsonl"), lines)
    }
}
