package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsMessage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AccountDetailsAction {
    @Serializable
    @SerialName("notify")
    data class Notify(
        val message: AccountDetailsMessage,
    ) : AccountDetailsAction
}
