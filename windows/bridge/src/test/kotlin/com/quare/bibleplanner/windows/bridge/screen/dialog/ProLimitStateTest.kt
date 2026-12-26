package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ProLimitStateTest {
    @Test
    fun `GIVEN the reason of the limit WHEN encoding the state THEN writes the names the app reads`() {
        // Given
        val state = ProLimitState(reason = PaywallTeaserReason.CHAPTER_LISTENING_FREE_LIMIT)

        // When
        val json = Json.encodeToString(ProLimitState.serializer(), state)

        // Then
        assertEquals(readContractLines("pro-limit-state.json").single(), json)
    }
}
