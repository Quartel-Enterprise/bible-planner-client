package com.quare.bibleplanner.feature.testertools.domain.model

sealed interface TesterActionResult {
    /*
     * Why: the server answers every allowance after any action, and whether the account is Pro as the functions that
     * enforce them ask, so the screen never works out a number or takes the device's entitlement for the account's.
     */
    data class Done(
        val isProAccount: Boolean,
        val quotas: List<TesterQuotaUsageModel>,
    ) : TesterActionResult

    data class Refused(
        val failure: TesterActionFailure,
    ) : TesterActionResult
}
