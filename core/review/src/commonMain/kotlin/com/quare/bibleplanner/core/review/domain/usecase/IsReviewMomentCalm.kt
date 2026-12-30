package com.quare.bibleplanner.core.review.domain.usecase

import androidx.navigation3.runtime.NavKey

fun interface IsReviewMomentCalm {
    suspend operator fun invoke(shownRoutes: List<NavKey>): Boolean
}
