package com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel

import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement

// Why: what the store reported, which the screen's state leaves out but its actions need (product ID, portal URL).
internal data class CurrentSubscription(
    val status: SubscriptionStatus.Pro,
    val management: SubscriptionManagement,
)
