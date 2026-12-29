package com.quare.bibleplanner.feature.reportaicontent.presentation.model

sealed interface ReportAiContentUiAction {
    // Why: address is for whoever has no email app to open the message in.
    data class OpenEmail(
        val mailto: String,
        val address: String,
    ) : ReportAiContentUiAction

    data class CopyAddress(
        val address: String,
    ) : ReportAiContentUiAction
}
