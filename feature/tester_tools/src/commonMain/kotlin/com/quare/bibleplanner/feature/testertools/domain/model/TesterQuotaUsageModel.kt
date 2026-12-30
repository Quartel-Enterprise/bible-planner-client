package com.quare.bibleplanner.feature.testertools.domain.model

data class TesterQuotaUsageModel(
    val quota: TesterQuota,
    val used: Int,
    val limit: Int,
) {
    val isSpent: Boolean get() = used >= limit

    val isUntouched: Boolean get() = used <= 0
}
