package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DeleteAccountAction {
    @Serializable
    @SerialName("error")
    data object Failed : DeleteAccountAction

    @Serializable
    @SerialName("deleted")
    data object Deleted : DeleteAccountAction
}
