package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AccountDetailsEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("account-details-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(AccountDetailsEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf<AccountDetailsEvent>(
                AccountDetailsEvent.ToggleDevices,
                AccountDetailsEvent.RenameDevice(id = "1"),
                AccountDetailsEvent.SignOutDevice(id = "2"),
                AccountDetailsEvent.Logout,
                AccountDetailsEvent.Close,
            ),
            events,
        )
    }
}
