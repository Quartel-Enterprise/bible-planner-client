package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class NavigationStateTest {
    @Test
    fun `GIVEN several entries WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = NavigationState(
            routes = listOf(
                RouteState(
                    id = 1,
                    kind = RouteKind.Main,
                ),
                RouteState(
                    id = 2,
                    kind = RouteKind.Day,
                ),
                RouteState(
                    id = 3,
                    kind = RouteKind.DeleteNotes,
                ),
            ),
        )

        // When
        val json = Json.encodeToString(NavigationState.serializer(), state)

        // Then
        assertEquals(readContractLines("navigation-state.json").single(), json)
    }
}
