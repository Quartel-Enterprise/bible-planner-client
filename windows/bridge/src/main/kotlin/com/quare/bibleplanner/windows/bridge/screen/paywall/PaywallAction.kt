package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallError
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface PaywallAction {
    @Serializable
    @SerialName("openLink")
    data class OpenLink(
        val url: String,
    ) : PaywallAction

    @Serializable
    @SerialName("showError")
    data class ShowError(
        val error: PaywallError,
        val storeName: String,
    ) : PaywallAction
}
