package com.quare.bibleplanner.core.provider.billing.domain.model

data class FailedPayment(
    // Why: when the store reported it, which tells one failure from a later one of the same subscription.
    val detectedTimestamp: Long,
    // Why: the last instant of Pro, with the extra days the store gives to fix the payment; null when unknown.
    val proEndTimestamp: Long?,
)
