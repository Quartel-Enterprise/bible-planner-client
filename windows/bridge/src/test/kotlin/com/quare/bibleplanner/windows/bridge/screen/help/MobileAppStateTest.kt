package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MobileAppStateTest {
    @Test
    fun `GIVEN a QR code WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = MobileAppState(
            qrCode = "AAEC",
        )

        // When
        val json = Json.encodeToString(MobileAppState.serializer(), state)

        // Then
        assertEquals(readContractLines("mobile-app-state.json").single(), json)
    }
}
