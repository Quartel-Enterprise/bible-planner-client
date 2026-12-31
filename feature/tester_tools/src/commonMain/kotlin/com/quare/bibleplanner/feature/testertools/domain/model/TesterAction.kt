package com.quare.bibleplanner.feature.testertools.domain.model

sealed interface TesterAction {
    data object ReadStatus : TesterAction

    data class Reset(
        val quota: TesterQuota,
    ) : TesterAction

    data object ResetAll : TesterAction

    data class Exhaust(
        val quota: TesterQuota,
    ) : TesterAction
}
