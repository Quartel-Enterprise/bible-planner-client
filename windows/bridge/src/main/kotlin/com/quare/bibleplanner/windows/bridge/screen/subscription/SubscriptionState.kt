package com.quare.bibleplanner.windows.bridge.screen.subscription

import kotlinx.serialization.Serializable

// Why: loaded is null for an account without a subscription, and while that isn't known.
@Serializable
internal data class SubscriptionState(
    val content: SubscriptionContent,
    val loaded: LoadedSubscriptionState?,
)
