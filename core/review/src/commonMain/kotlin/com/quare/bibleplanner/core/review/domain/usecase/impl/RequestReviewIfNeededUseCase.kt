package com.quare.bibleplanner.core.review.domain.usecase.impl

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import com.quare.bibleplanner.core.review.domain.ReviewPreferences
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.core.review.domain.usecase.IsReviewMomentCalm
import com.quare.bibleplanner.core.review.domain.usecase.RequestReviewIfNeeded
import com.quare.bibleplanner.core.review.domain.usecase.ShouldRequestReview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class RequestReviewIfNeededUseCase(
    private val shouldRequestReview: ShouldRequestReview,
    private val isReviewMomentCalm: IsReviewMomentCalm,
    private val requestInAppReview: RequestInAppReview,
    private val reviewPreferences: ReviewPreferences,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val appBackStack: AppBackStack,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val trackEvent: TrackEvent,
    private val appVersion: String,
) : RequestReviewIfNeeded {
    // Why: one chapter can finish a day, a book and a streak at once, and each would find no prompt recorded yet.
    private val requestMutex = Mutex()

    override suspend fun invoke(trigger: ReviewTrigger) {
        val shownRoutes = appBackStack.entries.value
        // Why: each achievement watches its own moment, so one that waited for another would miss someone leaving.
        if (!shouldRequestReview() || !isReviewMomentCalm(shownRoutes)) return
        requestMutex.withLock {
            // Why: the store may have kept an earlier request waiting, long enough for the person to move on.
            val isStillThere = appForegroundStateHolder.isForeground.value && appBackStack.entries.value == shownRoutes
            if (isStillThere && shouldRequestReview()) requestReview(trigger)
        }
    }

    // Why: the screen may close while the store answers, and a prompt that was shown must still be recorded.
    private suspend fun requestReview(trigger: ReviewTrigger) {
        withContext(NonCancellable) {
            if (!requestInAppReview()) return@withContext
            reviewPreferences.setLastPromptedVersion(appVersion)
            reviewPreferences.setLastPromptedAt(currentTimestampProvider.getCurrentTimestamp())
            trackEvent(
                name = AnalyticsEventNames.IN_APP_REVIEW_REQUESTED,
                params = mapOf(AnalyticsParams.TRIGGER to trigger.analyticsValue),
            )
        }
    }
}
