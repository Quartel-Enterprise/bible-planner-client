package com.quare.bibleplanner.core.provider.billing.domain.source

import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionPurchasesDelegate
import com.quare.bibleplanner.core.provider.billing.domain.usecase.KeepFailedPaymentCurrentUseCase
import com.quare.bibleplanner.core.provider.billing.mapper.StoreSubscriptionStatusMapper
import com.revenuecat.purchases.kmp.Purchases
import com.revenuecat.purchases.kmp.models.CacheFetchPolicy
import com.revenuecat.purchases.kmp.models.CustomerInfo
import com.revenuecat.purchases.kmp.result.awaitCustomerInfoResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

internal class BillingCustomerInfoSource(
    purchases: Purchases,
    keepFailedPaymentCurrent: KeepFailedPaymentCurrentUseCase,
    subscriptionStatusMapper: StoreSubscriptionStatusMapper,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val hasFailedPayment = MutableStateFlow<Boolean>(false)
    private val seedPolicies = listOf(
        CacheFetchPolicy.CACHED_OR_FETCHED,
        CacheFetchPolicy.FETCH_CURRENT,
    )

    val customerInfo: Flow<CustomerInfo> = callbackFlow {
        purchases.delegate = SubscriptionPurchasesDelegate { trySend(this) }
        seedPolicies.forEach { policy ->
            purchases.awaitCustomerInfoResult(policy).getOrNull()?.let(::trySend)
        }
        launch {
            keepFailedPaymentCurrent(
                hasFailedPayment = hasFailedPayment,
                refresh = {
                    purchases
                        .awaitCustomerInfoResult(
                            CacheFetchPolicy.FETCH_CURRENT,
                        ).getOrNull()
                        ?.let(::trySend)
                },
            )
        }
        awaitClose { purchases.delegate = null }
    }.onEach { customerInfo ->
        hasFailedPayment.value = subscriptionStatusMapper.map(customerInfo).failedPayment != null
    }.shareIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        replay = 1,
    )

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
