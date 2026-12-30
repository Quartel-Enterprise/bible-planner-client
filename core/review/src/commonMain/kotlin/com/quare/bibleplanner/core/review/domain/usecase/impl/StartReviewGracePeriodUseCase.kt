package com.quare.bibleplanner.core.review.domain.usecase.impl

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.review.domain.ReviewPreferences
import com.quare.bibleplanner.core.review.domain.usecase.StartReviewGracePeriod

internal class StartReviewGracePeriodUseCase(
    private val reviewPreferences: ReviewPreferences,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : StartReviewGracePeriod {
    override suspend fun invoke() {
        if (reviewPreferences.getFirstEligibleAt() != null) return
        reviewPreferences.setFirstEligibleAt(currentTimestampProvider.getCurrentTimestamp())
    }
}
