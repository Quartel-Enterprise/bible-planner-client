package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface PaywallEvent {
    @Serializable
    @SerialName("selectPlan")
    data class SelectPlan(
        val plan: SubscriptionPlanType,
    ) : PaywallEvent

    @Serializable
    @SerialName("subscribe")
    data object Subscribe : PaywallEvent

    // Why: for a checkout whose page was closed while the purchase still waits for it.
    @Serializable
    @SerialName("reopenCheckout")
    data object ReopenCheckout : PaywallEvent

    @Serializable
    @SerialName("restore")
    data object Restore : PaywallEvent

    @Serializable
    @SerialName("retry")
    data object Retry : PaywallEvent

    @Serializable
    @SerialName("openLegal")
    data class OpenLegal(
        val link: PaywallLegalLink,
    ) : PaywallEvent

    @Serializable
    @SerialName("back")
    data object Back : PaywallEvent
}
