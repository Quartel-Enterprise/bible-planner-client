package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

import kotlinx.datetime.LocalDateTime

data class FailedPaymentUiModel(
    // Why: the last day of Pro, ahead while the store waits for the payment and past once Pro ended.
    val proEndDate: LocalDateTime?,
    // Why: whether the store or portal has a page to change the payment in.
    val hasPaymentPage: Boolean,
)
