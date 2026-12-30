package com.quare.bibleplanner.windows.bridge.screen.subscription

import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.ProPerk
import kotlinx.serialization.Serializable

/*
 * Why: loaded is null for an account without a subscription, and while that isn't known. perks is what the Pro gives in
 * this app.
 */
@Serializable
internal data class SubscriptionState(
    val content: SubscriptionContent,
    val loaded: LoadedSubscriptionState?,
    val perks: List<ProPerk>,
)
