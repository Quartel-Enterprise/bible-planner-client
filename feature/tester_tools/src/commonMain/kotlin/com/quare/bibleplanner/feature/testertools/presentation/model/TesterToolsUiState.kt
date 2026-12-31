package com.quare.bibleplanner.feature.testertools.presentation.model

import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuotaUsageModel

data class TesterToolsUiState(
    val status: TesterToolsStatus,
    val isProAccount: Boolean,
    val quotas: List<TesterQuotaUsageModel>,
) {
    // Why: nothing reads the free allowances of a Pro account, so changing them there would show nothing.
    val areActionsEnabled: Boolean
        get() = status == TesterToolsStatus.READY && !isProAccount

    val isResetAllEnabled: Boolean
        get() = areActionsEnabled && quotas.any { usage -> !usage.isUntouched }

    fun isResetEnabled(usage: TesterQuotaUsageModel): Boolean = areActionsEnabled && !usage.isUntouched

    fun isExhaustEnabled(usage: TesterQuotaUsageModel): Boolean = areActionsEnabled && !usage.isSpent
}
