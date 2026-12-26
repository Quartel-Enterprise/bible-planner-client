package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteAccountStateTest {
    @Test
    fun `GIVEN a deletion that can be confirmed WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = DeleteAccountState(
            status = DeleteAccountStatus.Asking,
            keyword = "DELETE",
            isConfirmEnabled = true,
            isPro = true,
            store = PurchaseStore.PLAY_STORE,
        )

        // When
        val json = Json.encodeToString(DeleteAccountState.serializer(), state)

        // Then
        assertEquals(readContractLines("delete-account-state.json").single(), json)
    }
}
