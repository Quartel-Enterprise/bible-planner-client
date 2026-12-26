package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LanguageStateTest {
    @Test
    fun `GIVEN a language that syncs WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = LanguageState(
            locale = "pt-BR",
            locales = listOf("en", "pt-BR", "es"),
            isSyncOn = true,
        )

        // When
        val json = Json.encodeToString(LanguageState.serializer(), state)

        // Then
        assertEquals(readContractLines("language-state.json").single(), json)
    }
}
