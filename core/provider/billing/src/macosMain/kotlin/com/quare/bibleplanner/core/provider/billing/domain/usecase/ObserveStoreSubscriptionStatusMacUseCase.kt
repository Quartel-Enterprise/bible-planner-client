package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.source.MacStoreCustomerInfoSource
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ObserveStoreSubscriptionStatusMacUseCase(
    private val customerInfoSource: MacStoreCustomerInfoSource,
    private val subscriptionStatusMapper: MacStoreSubscriptionStatusMapper,
) : ObserveStoreSubscriptionStatus {
    override fun invoke(): Flow<SubscriptionStatus> = customerInfoSource.customerInfo.map(subscriptionStatusMapper::map)
}
