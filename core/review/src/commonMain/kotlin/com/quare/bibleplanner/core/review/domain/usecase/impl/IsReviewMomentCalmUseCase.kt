package com.quare.bibleplanner.core.review.domain.usecase.impl

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptPreferences
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.review.domain.ReviewSession
import com.quare.bibleplanner.core.review.domain.isReviewInterruption
import com.quare.bibleplanner.core.review.domain.usecase.IsReviewMomentCalm
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the prompt must not cover what the person is about to do, so it waits a moment after the
 * achievement and gives up when they moved on meanwhile; the next achievement asks again.
 */
internal class IsReviewMomentCalmUseCase(
    private val appBackStack: AppBackStack,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val reviewSession: ReviewSession,
    private val updatePromptPreferences: UpdatePromptPreferences,
    private val checkForUpdate: CheckForUpdate,
) : IsReviewMomentCalm {
    private val settleTime: Duration = 2.seconds

    override suspend fun invoke(shownRoutes: List<NavKey>): Boolean {
        // Why: the celebration of the day is still open, and closing it asks for itself.
        if (shownRoutes.any { it is DayReadingCompleteNavRoute }) return false
        if (hasInterruption(shownRoutes)) return false
        return coroutineScope {
            val isUpdatePending = async { checkForUpdate() is UpdateAvailability.Pending }
            delay(settleTime)
            !isUpdatePending.await() &&
                !hasInterruption(shownRoutes) &&
                appForegroundStateHolder.isForeground.value &&
                appBackStack.entries.value == shownRoutes
        }
    }

    private suspend fun hasInterruption(shownRoutes: List<NavKey>): Boolean = reviewSession.isInterrupted ||
        shownRoutes.any { it.isReviewInterruption } ||
        (updatePromptPreferences.getLastPromptedAt() ?: 0L) >= reviewSession.startedAt
}
