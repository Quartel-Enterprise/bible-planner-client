package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchStatus
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class WatchStateTest {
    @Test
    fun `GIVEN a code that was refused WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = WatchState(
            code = "K7M2QD",
            status = ConnectWatchStatus.INVALID_CODE,
            canConnect = true,
            isBusy = false,
        )

        // When
        val json = Json.encodeToString(WatchState.serializer(), state)

        // Then
        assertEquals(readContractLines("watch-state.json").single(), json)
    }
}
