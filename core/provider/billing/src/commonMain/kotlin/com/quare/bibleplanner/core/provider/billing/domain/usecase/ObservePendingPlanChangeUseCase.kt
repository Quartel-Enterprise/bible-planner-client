package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/*
 * Why: the kept change only holds while the subscription is the one it was made on and still renews on that date.
 * Once the store applied it, the subscriber canceled, or the plan changed some other way, it shows no more.
 */
internal class ObservePendingPlanChangeUseCase(
    private val pendingPlanChangeRepository: PendingPlanChangeRepository,
    private val getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase,
) : ObservePendingPlanChange {
    override fun invoke(): Flow<PendingPlanChange?> = combine(
        pendingPlanChangeRepository.observe(),
        getSubscriptionStatusFlow(),
    ) { pending, status ->
        pending?.takeIf { status is SubscriptionStatus.Pro && it.holdsFor(status) }
    }

    private fun PendingPlanChange.holdsFor(status: SubscriptionStatus.Pro): Boolean =
        status.productIdentifier == fromProductIdentifier &&
            status.planType != targetPlan &&
            status.willRenew &&
            // Why: the renewal's day, not its local time, which moves when the device changes time zone.
            status.expirationDate?.date == effectiveDate.date
}
