package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ThemeStateTest {
    @Test
    fun `GIVEN a theme that syncs WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ThemeState(
            theme = Theme.DARK,
            themes = listOf(Theme.LIGHT, Theme.DARK, Theme.SYSTEM),
            contrast = ContrastType.Medium,
            isSyncOn = true,
            isCoverAnimationsOn = false,
        )

        // When
        val json = Json.encodeToString(ThemeState.serializer(), state)

        // Then
        assertEquals(readContractLines("theme-state.json").single(), json)
    }
}
