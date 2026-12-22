package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/*
 * Why: the kept change only holds while the subscription is the one it was made on and still renews on that date.
 * Once the store applied it, the subscriber canceled, the plan changed some other way or another account signed in,
 * it no longer applies and is dropped, so it never comes back for someone else.
 */
internal class ObservePendingPlanChangeUseCase(
    private val pendingPlanChangeRepository: PendingPlanChangeRepository,
    private val getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase,
) : ObservePendingPlanChange {
    override fun invoke(): Flow<PendingPlanChange?> = combine(
        pendingPlanChangeRepository.observe(),
        getSubscriptionStatusFlow(),
    ) { pending, status ->
        when {
            pending == null -> null

            status is SubscriptionStatus.Pro && pending.holdsFor(status) -> pending

            // Why: an unknown status (null) says nothing yet, so the change is only hidden, not dropped.
            status == null -> null

            else -> {
                pendingPlanChangeRepository.clear()
                null
            }
        }
    }.distinctUntilChanged()

    // Why: the same product means the current plan, so it isn't the target plan yet.
    private fun PendingPlanChange.holdsFor(status: SubscriptionStatus.Pro): Boolean =
        status.productIdentifier == fromProductIdentifier &&
            status.willRenew &&
            status.expirationTimestamp == effectiveTimestamp
}
