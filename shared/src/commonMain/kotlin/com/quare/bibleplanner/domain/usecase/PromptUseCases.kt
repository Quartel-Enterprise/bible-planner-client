package com.quare.bibleplanner.domain.usecase

import com.quare.bibleplanner.core.review.domain.usecase.ObserveReviewMoments
import com.quare.bibleplanner.feature.paymentfailed.domain.usecase.ObservePaymentFailedNotice

// Why: what the app shows by itself over whatever screen is open.
internal data class PromptUseCases(
    val observeReviewMoments: ObserveReviewMoments,
    val observePaymentFailedNotice: ObservePaymentFailedNotice,
)
