package com.quare.bibleplanner.core.review.domain.usecase.impl

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptPreferences
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.review.domain.DayCelebration
import com.quare.bibleplanner.core.review.domain.ReviewSession
import com.quare.bibleplanner.core.review.domain.isReaderOnTop
import com.quare.bibleplanner.core.review.domain.isReviewInterruption
import com.quare.bibleplanner.core.review.domain.usecase.IsReviewMomentCalm
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select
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
    private val dayCelebration: DayCelebration,
    private val bookFinales: BookFinales,
    private val updatePromptPreferences: UpdatePromptPreferences,
    private val checkForUpdate: CheckForUpdate,
) : IsReviewMomentCalm {
    private val settleTime: Duration = 2.seconds

    override suspend fun invoke(shownRoutes: List<NavKey>): Boolean {
        // Why: the celebration of the day or of the book is still open, and closing it asks for itself.
        if (isCelebrating(shownRoutes) || shownRoutes.any { it.isCelebration }) return false
        if (shownRoutes.any { it.isReviewInterruption } || hasInterruption()) return false
        return isStayingCalm(shownRoutes) &&
            !hasInterruption() &&
            !isCelebrating(shownRoutes) &&
            !hasMovedOn(
                shownRoutes = shownRoutes,
                currentRoutes = appBackStack.entries.value,
                isForeground = appForegroundStateHolder.isForeground.value,
            )
    }

    private suspend fun isStayingCalm(shownRoutes: List<NavKey>): Boolean = coroutineScope {
        val isUpdatePending = async { checkForUpdate() is UpdateAvailability.Pending }
        val settling = async {
            delay(settleTime)
            !isUpdatePending.await()
        }
        // Why: someone who left and is already back moved on too, and is starting something else.
        val movingOn = async { awaitMovingOn(shownRoutes) }
        val isCalm = select {
            movingOn.onAwait { false }
            settling.onAwait { it }
        }
        // Why: the update check can take long on a slow network, and nobody waits for its answer anymore.
        coroutineContext.cancelChildren()
        isCalm
    }

    private suspend fun awaitMovingOn(shownRoutes: List<NavKey>) {
        combine(appBackStack.entries, appForegroundStateHolder.isForeground) { currentRoutes, isForeground ->
            hasMovedOn(
                shownRoutes = shownRoutes,
                currentRoutes = currentRoutes,
                isForeground = isForeground,
            )
        }.first { hasMovedOn -> hasMovedOn }
    }

    private fun hasMovedOn(
        shownRoutes: List<NavKey>,
        currentRoutes: List<NavKey>,
        isForeground: Boolean,
    ): Boolean = !isForeground || currentRoutes != shownRoutes

    // Why: the banner stays in its reader while other screens cover it, out of sight.
    private fun isCelebrating(shownRoutes: List<NavKey>): Boolean =
        bookFinales.isPresenting || (dayCelebration.isShown && shownRoutes.isReaderOnTop)

    private val NavKey.isCelebration: Boolean
        get() = this is DayReadingCompleteNavRoute || this is BookFinaleNavRoute

    private suspend fun hasInterruption(): Boolean = reviewSession.isInterrupted ||
        (updatePromptPreferences.getLastPromptedAt() ?: 0L) >= reviewSession.startedAt
}
