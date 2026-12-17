package com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel

import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsDialog

internal data class SubscriptionDetailsInteraction(
    val isBusy: Boolean,
    val dialog: SubscriptionDetailsDialog?,
)
