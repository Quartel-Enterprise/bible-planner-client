package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PixQrStateTest {
    @Test
    fun `GIVEN a picture WHEN encoding the state THEN writes the names the app reads`() {
        // Given
        val state = PixQrState(picture = "cXI=")

        // When
        val json = Json.encodeToString(PixQrState.serializer(), state)

        // Then
        assertEquals(readContractLines("pix-qr-state.json").single(), json)
    }
}
