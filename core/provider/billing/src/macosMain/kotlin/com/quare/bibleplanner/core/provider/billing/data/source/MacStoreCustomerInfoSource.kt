package com.quare.bibleplanner.core.provider.billing.data.source

import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreBilling
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreCustomerInfo
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreFetchPolicy
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.domain.usecase.KeepFailedPaymentCurrentUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

/*
 * Why: the cached customer first, so the screens don't wait on the network, then the current one. RevenueCat's stream
 * starts with the cached customer too, so a customer equal to the last one is dropped.
 */
internal class MacStoreCustomerInfoSource(
    macStoreBilling: MacStoreBilling,
    keepFailedPaymentCurrent: KeepFailedPaymentCurrentUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val hasFailedPayment = MutableStateFlow<Boolean>(false)
    private val seedPolicies = listOf(
        MacStoreFetchPolicy.CACHED_OR_FETCHED,
        MacStoreFetchPolicy.FETCH_CURRENT,
    )

    val customerInfo: Flow<MacStoreCustomerInfo> = callbackFlow {
        macStoreBilling.setCustomerInfoListener { customerInfo -> trySend(customerInfo) }
        seedPolicies.forEach { policy ->
            macStoreBilling.getCustomerInfo(policy)?.let(::trySend)
        }
        launch {
            keepFailedPaymentCurrent(
                hasFailedPayment = hasFailedPayment,
                refresh = { macStoreBilling.getCustomerInfo(MacStoreFetchPolicy.FETCH_CURRENT)?.let(::trySend) },
            )
        }
        awaitClose { macStoreBilling.setCustomerInfoListener(null) }
    }.distinctUntilChanged()
        .onEach { customerInfo ->
            hasFailedPayment.value = customerInfo.entitlements
                .any { entitlement ->
                    entitlement.identifier == PRO_ENTITLEMENT_ID && entitlement.billingIssueDetectedAtMillis != null
                }
        }.shareIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            replay = 1,
        )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
