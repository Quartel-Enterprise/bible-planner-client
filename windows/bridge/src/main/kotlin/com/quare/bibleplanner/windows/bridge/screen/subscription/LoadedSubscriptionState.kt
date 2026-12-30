package com.quare.bibleplanner.windows.bridge.screen.subscription

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsDialog
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/*
 * Why: store is null for a Pro that was granted, not bought. A plan is only changed in the subscriber portal here, so
 * neither a change that waits for the renewal nor one on its way crosses.
 */
@Serializable
internal data class LoadedSubscriptionState(
    val plan: ProPlanType,
    val purchaseDate: LocalDate?,
    val expirationDate: LocalDate?,
    val isEndless: Boolean,
    val willRenew: Boolean,
    val store: PurchaseStore?,
    val management: SubscriptionManagement,
    val hasManagePage: Boolean,
    val planSwitch: PlanSwitchState?,
    val isOffline: Boolean,
    val dialog: SubscriptionDetailsDialog?,
)
