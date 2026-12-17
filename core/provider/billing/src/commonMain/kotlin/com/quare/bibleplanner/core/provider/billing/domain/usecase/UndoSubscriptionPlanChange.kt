package com.quare.bibleplanner.core.provider.billing.domain.usecase

fun interface UndoSubscriptionPlanChange {
    suspend operator fun invoke(): Result<Unit>
}
