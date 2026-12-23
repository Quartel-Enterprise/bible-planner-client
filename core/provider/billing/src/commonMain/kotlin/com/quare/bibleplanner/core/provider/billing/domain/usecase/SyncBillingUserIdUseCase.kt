package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.analytics.domain.usecase.GetAppInstanceId
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledUserId
import kotlinx.coroutines.flow.collectLatest

internal class SyncBillingUserIdUseCase(
    private val observeSettledUserId: ObserveSettledUserId,
    private val getAppInstanceId: GetAppInstanceId,
    private val billingUserAccount: BillingUserAccount,
) : SyncBillingUserId {
    override suspend fun invoke() {
        // Why: logging out while the session is unknown creates a new anonymous customer in RevenueCat.
        observeSettledUserId().collectLatest { userId ->
            if (userId != null) {
                billingUserAccount.logIn(userId)
            } else {
                billingUserAccount.logOut()
            }
            billingUserAccount.setFirebaseAppInstanceId(getAppInstanceId())
        }
    }
}
