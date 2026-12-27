package com.quare.bibleplanner.windows.bridge.screen.subscription

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SubscriptionEvent {
    // Why: opens the page that manages it, which also reactivates one that was canceled.
    @Serializable
    @SerialName("manage")
    data object Manage : SubscriptionEvent

    @Serializable
    @SerialName("switchPlan")
    data object SwitchPlan : SubscriptionEvent

    @Serializable
    @SerialName("confirmSwitch")
    data object ConfirmSwitch : SubscriptionEvent

    @Serializable
    @SerialName("cancelSubscription")
    data object CancelSubscription : SubscriptionEvent

    @Serializable
    @SerialName("confirmCancel")
    data object ConfirmCancel : SubscriptionEvent

    @Serializable
    @SerialName("keepPro")
    data object KeepPro : SubscriptionEvent

    @Serializable
    @SerialName("dismissDialog")
    data object DismissDialog : SubscriptionEvent

    @Serializable
    @SerialName("seePro")
    data object SeePro : SubscriptionEvent

    @Serializable
    @SerialName("back")
    data object Back : SubscriptionEvent
}
