package com.quare.bibleplanner.feature.read.presentation.daycompletion

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.awaitClosed
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.plan.domain.usecase.GetCompletedDayForChapter
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.usecase.ObserveStudySuggestionSettings
import com.quare.bibleplanner.core.review.domain.DayCelebration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

internal class ReadDayCompletion(
    private val navigator: Navigator,
    private val appBackStack: AppBackStack,
    private val getCompletedDayForChapter: GetCompletedDayForChapter,
    private val reviewRequester: DayCompletionReviewRequester,
    private val dayCelebration: DayCelebration,
    private val scope: CoroutineScope,
    observeStudySuggestionSettings: ObserveStudySuggestionSettings,
) {
    // Why: unmarking the last chapter and marking it again completes nothing new.
    private val daysAskedAbout = mutableSetOf<PlanDayLocationModel>()

    // Why: followed from its opening, since the person may close it before anyone waits for that.
    private var sheetClosing: Job? = null

    var isCloseAwaited = false
        private set

    val banner: StateFlow<PlanDayLocationModel?>
        field = MutableStateFlow<PlanDayLocationModel?>(null)

    /*
     * Why: SharingStarted.Eagerly keeps the setting warm so the tap that ends a day never
     * waits on the preference.
     */
    private val studySuggestionSettings: StateFlow<StudySuggestionSettingsModel?> =
        observeStudySuggestionSettings()
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )

    init {
        // Why: leaving the reader takes the banner with it, without anyone dismissing it.
        scope.coroutineContext.job.invokeOnCompletion { banner.value?.let(dayCelebration::onClosed) }
    }

    /*
     * Why: safety net for a tap that beat the day completion candidates (cold screen, off-screen
     * chapter). The reader never knows which plan day opened it, so the day is looked up
     * from the chapter.
     */
    suspend fun checkChapter(
        bookId: BookId,
        chapterNumber: Int,
    ) {
        val day = getCompletedDayForChapter(
            bookId = bookId,
            chapterNumber = chapterNumber,
        ) ?: return
        present(day)
    }

    /*
     * Why: settings not yet loaded fall back to the sheet rather than swallowing a
     * celebration the reader just earned.
     */
    fun present(day: PlanDayLocationModel) {
        val settings = studySuggestionSettings.value
        when {
            settings == null -> openSheet(day)

            // Why: with the suggestion turned off nothing is shown to close, so the day itself is the moment.
            !settings.isEnabled -> requestReviewOnce(day) { reviewRequester.request() }

            settings.mode == StudySuggestionMode.BANNER -> showBanner(day)

            else -> openSheet(day)
        }
    }

    // Why: true when a day was celebrated, which returns once its banner or sheet is gone.
    suspend fun awaitClosed(): Boolean {
        if (sheetClosing == null && banner.value == null) return false
        isCloseAwaited = true
        try {
            // Why: another day may end meanwhile, and it has a sheet or banner of its own.
            while (sheetClosing != null || banner.value != null) {
                val closing = sheetClosing
                closing?.join()
                if (sheetClosing === closing) sheetClosing = null
                banner.first { it == null }
            }
        } finally {
            isCloseAwaited = false
        }
        return true
    }

    fun dismissBanner() {
        val day = banner.value ?: return
        banner.update { null }
        dayCelebration.onClosed(day)
        requestReviewOnce(day) { reviewRequester.request() }
    }

    private fun showBanner(day: PlanDayLocationModel) {
        banner.value?.let(dayCelebration::onClosed)
        banner.update { day }
        dayCelebration.onShown(day)
    }

    private fun openSheet(day: PlanDayLocationModel) {
        val route = day.toDayReadingCompleteRoute()
        navigator.navigate(route)
        sheetClosing = scope.launch { appBackStack.awaitClosed(route) }
        // Why: the sheet can be closed without its ViewModel knowing (a swipe, the back gesture).
        requestReviewOnce(day) { reviewRequester.requestAfterClosing(route) }
    }

    private fun requestReviewOnce(
        day: PlanDayLocationModel,
        request: suspend () -> Unit,
    ) {
        if (daysAskedAbout.add(day)) scope.launch { request() }
    }

    private fun PlanDayLocationModel.toDayReadingCompleteRoute(): DayReadingCompleteNavRoute =
        DayReadingCompleteNavRoute(
            dayNumber = dayNumber,
            weekNumber = weekNumber,
            readingPlanType = readingPlanType.name,
        )
}
