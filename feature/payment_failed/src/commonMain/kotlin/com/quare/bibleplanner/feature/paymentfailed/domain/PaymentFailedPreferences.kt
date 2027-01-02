package com.quare.bibleplanner.feature.paymentfailed.domain

// Why: not synced on purpose; each device tells once about a payment that failed.
internal interface PaymentFailedPreferences {
    suspend fun getNoticedFailureTimestamp(): Long?

    suspend fun setNoticedFailureTimestamp(timestamp: Long)
}
