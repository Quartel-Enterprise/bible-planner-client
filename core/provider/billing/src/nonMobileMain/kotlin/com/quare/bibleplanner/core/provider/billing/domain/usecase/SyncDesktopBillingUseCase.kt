package com.quare.bibleplanner.core.provider.billing.domain.usecase

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal class SyncDesktopBillingUseCase(
    private val syncBillingUserId: SyncBillingUserIdUseCase,
    private val keepSubscriptionStatusCurrent: KeepSubscriptionStatusCurrentUseCase,
) : SyncBillingUserId {
    override suspend fun invoke() {
        coroutineScope {
            launch { keepSubscriptionStatusCurrent() }
            syncBillingUserId()
        }
    }
}
