package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.source.BillingCustomerInfoSource
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.toProEntitlement
import com.quare.bibleplanner.core.provider.billing.mapper.toPurchaseStore
import com.revenuecat.purchases.kmp.models.CustomerInfo
import com.revenuecat.purchases.kmp.models.Store
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ObserveStoreSubscriptionStatusUseCase(
    private val customerInfoSource: BillingCustomerInfoSource,
    private val proPlanTypeMapper: ProPlanTypeMapper,
    private val managementUrlMapper: ManagementUrlMapper,
    private val appSubscriptionCatalog: AppSubscriptionCatalog,
) : ObserveStoreSubscriptionStatus {
    override fun invoke(): Flow<SubscriptionStatus> = customerInfoSource.customerInfo.map { it.toSubscriptionStatus() }

    private fun CustomerInfo.toSubscriptionStatus(): SubscriptionStatus {
        val entitlement = toProEntitlement()
        return if (entitlement != null) {
            // Why: debug builds buy from RevenueCat's Test Store, which stands in for this app's own store.
            val store = if (entitlement.store == Store.TEST_STORE) {
                appSubscriptionCatalog.store
            } else {
                entitlement.store.toPurchaseStore()
            }
            SubscriptionStatus.Pro(
                planType = proPlanTypeMapper.map(entitlement.productIdentifier),
                productIdentifier = entitlement.productIdentifier,
                purchaseTimestamp = entitlement.latestPurchaseDateMillis,
                expirationTimestamp = entitlement.expirationDateMillis,
                willRenew = entitlement.willRenew,
                store = store,
                managementUrl = managementUrlMapper.map(
                    store = store,
                    subscriptionUrl = subscriptionsByProductIdentifier[entitlement.productIdentifier]
                        ?.managementUrlString,
                    customerUrl = managementUrlString,
                ),
            )
        } else {
            SubscriptionStatus.Free
        }
    }
}
