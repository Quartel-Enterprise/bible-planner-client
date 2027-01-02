package com.quare.bibleplanner.feature.paymentfailed.presentation.model

sealed interface PaymentFailedUiAction {
    data class OpenLink(
        val url: String,
    ) : PaymentFailedUiAction
}
