package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoginActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(LoginAction.OpenPage(url = "https://example.com"))

        // When
        val lines = actions.map { action -> Json.encodeToString(LoginAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("login-actions.jsonl"), lines)
    }
}
