package com.quare.bibleplanner.feature.testertools.domain.model

sealed interface TesterActionResult {
    // Why: the server answers every allowance after any action, so the screen never works out a number by itself.
    data class Done(
        val quotas: List<TesterQuotaUsageModel>,
    ) : TesterActionResult

    data class Refused(
        val failure: TesterActionFailure,
    ) : TesterActionResult
}
