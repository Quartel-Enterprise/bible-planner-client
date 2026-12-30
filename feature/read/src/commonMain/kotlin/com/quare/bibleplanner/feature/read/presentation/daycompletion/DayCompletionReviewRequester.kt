package com.quare.bibleplanner.feature.read.presentation.daycompletion

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.plan.domain.usecase.ObserveReadDaysCount
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.core.review.domain.usecase.RequestReviewIfNeeded
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the end of a day's reading is the calmest moment to ask for a review, once the celebration is
 * over and only if the person stays in the reader instead of going on to the study it offers.
 */
internal class DayCompletionReviewRequester(
    private val appBackStack: AppBackStack,
    private val observeReadDaysCount: ObserveReadDaysCount,
    private val requestReviewIfNeeded: RequestReviewIfNeeded,
) {
    // Why: with nothing to close, the day is celebrated before its last chapter is saved.
    private val timeToSaveDay: Duration = 5.seconds

    suspend fun requestAfterClosing(celebration: NavKey) {
        appBackStack.entries.first { routes -> celebration in routes }
        appBackStack.entries.first { routes -> celebration !in routes }
        request()
    }

    suspend fun request() {
        if (!isReaderOnTop()) return
        withTimeoutOrNull(timeToSaveDay) {
            observeReadDaysCount().first { readDays -> readDays >= MIN_READ_DAYS }
        } ?: return
        if (isReaderOnTop()) requestReviewIfNeeded(ReviewTrigger.DAY_COMPLETED)
    }

    // Why: on a wide window the study beside the reader is an entry of its own, over the reader's.
    private fun isReaderOnTop(): Boolean = appBackStack.entries.value.lastOrNull().let { route ->
        route is ReadNavRoute || (route is ChapterStudyNavRoute && route.isCompanion)
    }

    private companion object {
        const val MIN_READ_DAYS = 3
    }
}
