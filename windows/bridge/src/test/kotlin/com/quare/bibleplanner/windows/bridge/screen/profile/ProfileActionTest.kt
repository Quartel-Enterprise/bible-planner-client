package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ProfileActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            ProfileAction.OpenLink(url = "https://example.com"),
            ProfileAction.Notify(notice = ProfileNotice.NoProgressToDelete),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(ProfileAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("profile-actions.jsonl"), lines)
    }
}
