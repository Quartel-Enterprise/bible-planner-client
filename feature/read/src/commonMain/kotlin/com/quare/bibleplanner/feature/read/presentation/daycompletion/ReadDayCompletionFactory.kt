package com.quare.bibleplanner.feature.read.presentation.daycompletion

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.plan.domain.usecase.GetCompletedDayForChapter
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.usecase.ObserveStudySuggestionSettings
import com.quare.bibleplanner.core.review.domain.DayCelebration
import kotlinx.coroutines.CoroutineScope

internal class ReadDayCompletionFactory(
    private val navigator: Navigator,
    private val appBackStack: AppBackStack,
    private val getCompletedDayForChapter: GetCompletedDayForChapter,
    private val observeStudySuggestionSettings: ObserveStudySuggestionSettings,
    private val reviewRequester: DayCompletionReviewRequester,
    private val dayCelebration: DayCelebration,
) {
    fun create(scope: CoroutineScope): ReadDayCompletion = ReadDayCompletion(
        navigator = navigator,
        appBackStack = appBackStack,
        getCompletedDayForChapter = getCompletedDayForChapter,
        reviewRequester = reviewRequester,
        dayCelebration = dayCelebration,
        scope = scope,
        observeStudySuggestionSettings = observeStudySuggestionSettings,
    )
}
