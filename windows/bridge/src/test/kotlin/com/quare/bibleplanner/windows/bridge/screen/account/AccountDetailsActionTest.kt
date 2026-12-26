package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsMessage
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AccountDetailsActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf<AccountDetailsAction>(
            AccountDetailsAction.Notify(message = AccountDetailsMessage.DEVICE_SIGNED_OUT),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(AccountDetailsAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("account-details-actions.jsonl"), lines)
    }
}
