package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/*
 * Why: the payment is fixed in the store or the portal, out of the app, and the stores' SDKs only ask again when their
 * own cache is old. So while a payment is failed, the app asks when it comes back to the foreground and every few minutes.
 */
internal class KeepFailedPaymentCurrentUseCase(
    private val appForegroundStateHolder: AppForegroundStateHolder,
) {
    private val refreshInterval: Duration = 5.minutes

    suspend operator fun invoke(
        hasFailedPayment: Flow<Boolean>,
        refresh: suspend () -> Unit,
    ) {
        hasFailedPayment
            .distinctUntilChanged()
            .collectLatest { isFailed -> if (isFailed) refreshInForeground(refresh) }
    }

    private suspend fun refreshInForeground(refresh: suspend () -> Unit) {
        // Why: the answer that told of the failure is as new as another one would be.
        var hasFreshAnswer = appForegroundStateHolder.isForeground.value
        appForegroundStateHolder.isForeground.collectLatest { isForeground ->
            if (isForeground && hasFreshAnswer) delay(refreshInterval)
            hasFreshAnswer = false
            while (isForeground) {
                refresh()
                delay(refreshInterval)
            }
        }
    }
}
