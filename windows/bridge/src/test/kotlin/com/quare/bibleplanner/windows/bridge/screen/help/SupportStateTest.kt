package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SupportStateTest {
    @Test
    fun `GIVEN the support of a Pro account WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = SupportState(
            email = "support@example.com",
            appVersion = "2.18.0",
            locale = "pt-BR",
            accountEmail = "ana@example.com",
            isPro = true,
            hasWhatsApp = true,
        )

        // When
        val json = Json.encodeToString(SupportState.serializer(), state)

        // Then
        assertEquals(readContractLines("support-state.json").single(), json)
    }
}
