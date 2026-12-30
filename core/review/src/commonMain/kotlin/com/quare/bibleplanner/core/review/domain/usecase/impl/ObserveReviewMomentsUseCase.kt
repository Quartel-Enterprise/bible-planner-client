package com.quare.bibleplanner.core.review.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.provider.analytics.domain.TrackedEventNames
import com.quare.bibleplanner.core.review.domain.ReviewSession
import com.quare.bibleplanner.core.review.domain.failureEventsShown
import com.quare.bibleplanner.core.review.domain.isReviewInterruption
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.core.review.domain.usecase.ObserveReviewMoments
import com.quare.bibleplanner.core.review.domain.usecase.RequestReviewIfNeeded
import com.quare.bibleplanner.core.review.domain.usecase.StartReviewGracePeriod
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/*
 * Why: a book can be finished from any screen and an interruption can come from any other, so both
 * are followed from one place for as long as the app is open.
 */
internal class ObserveReviewMomentsUseCase(
    private val startReviewGracePeriod: StartReviewGracePeriod,
    private val requestReviewIfNeeded: RequestReviewIfNeeded,
    private val reviewSession: ReviewSession,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val appBackStack: AppBackStack,
    private val trackedEventNames: TrackedEventNames,
    private val bookCompletionNotifier: BookCompletionNotifier,
) : ObserveReviewMoments {
    override suspend fun invoke() {
        coroutineScope {
            launch { startReviewGracePeriod() }
            launch {
                appForegroundStateHolder.isForeground.collect { isForeground ->
                    if (isForeground) reviewSession.onForegrounded() else reviewSession.onBackgrounded()
                }
            }
            launch {
                appBackStack.entries.collect { routes ->
                    if (routes.any { it.isReviewInterruption }) reviewSession.onInterrupted()
                }
            }
            launch {
                trackedEventNames.names.collect { name ->
                    if (name in failureEventsShown) reviewSession.onInterrupted()
                }
            }
            launch {
                bookCompletionNotifier.completedBooks.collect {
                    // Why: a request takes seconds to decide, and it is about the screens shown when the book ended.
                    launch { requestReviewIfNeeded(ReviewTrigger.BOOK_COMPLETED) }
                }
            }
        }
    }
}
