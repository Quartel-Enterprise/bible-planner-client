package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.feature.dayreadingcomplete.domain.model.StudyCtaState
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteBannerUiAction
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteBannerUiEvent
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiAction
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiEvent
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiState
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.ReadingReminderOfferUiState
import software.quare.loadable.valueOrNull

internal class CompletionMapper(
    private val getLabel: (List<PassageModel>) -> String = { passages -> passages.getReadingLabel() },
) {
    fun mapState(state: DayReadingCompleteUiState): CompletionState = CompletionState(
        day = (state as? DayReadingCompleteUiState.Loaded)?.let { loaded ->
            CompletedDayState(
                timing = loaded.timing,
                plannedReadDate = loaded.plannedReadDate,
                reading = getLabel(loaded.passages),
                chapterCount = loaded.chapterCount,
                study = loaded.ctaState.valueOrNull()?.let(::mapStudy),
                reminderOffer = mapReminderOfferOrNull(loaded.reminderOffer),
            )
        },
    )

    fun mapDialogEvent(
        event: CompletionEvent,
        state: DayReadingCompleteUiState,
    ): DayReadingCompleteUiEvent = when (event) {
        CompletionEvent.OpenStudy -> DayReadingCompleteUiEvent.OnCtaClick(state.toLabel())
        CompletionEvent.NeverShowAgain -> DayReadingCompleteUiEvent.OnNeverShowAgainClick
        CompletionEvent.AcceptReminder -> DayReadingCompleteUiEvent.OnReminderAcceptClick
        CompletionEvent.DeclineReminder -> DayReadingCompleteUiEvent.OnReminderDeclineClick
        CompletionEvent.Close -> DayReadingCompleteUiEvent.OnDismiss
    }

    fun mapDialogAction(action: DayReadingCompleteUiAction): CompletionAction = when (action) {
        is DayReadingCompleteUiAction.ShowSnackBar -> CompletionAction.Notify(action.message)
    }

    // Why: null for what only the dialog offers.
    fun mapBannerEventOrNull(
        event: CompletionEvent,
        state: DayReadingCompleteUiState,
    ): DayReadingCompleteBannerUiEvent? = when (event) {
        CompletionEvent.OpenStudy -> DayReadingCompleteBannerUiEvent.OnCtaClick(state.toLabel())

        CompletionEvent.NeverShowAgain,
        CompletionEvent.AcceptReminder,
        CompletionEvent.DeclineReminder,
        -> null

        CompletionEvent.Close -> DayReadingCompleteBannerUiEvent.OnDismissClick
    }

    fun mapBannerAction(action: DayReadingCompleteBannerUiAction): CompletionAction = when (action) {
        is DayReadingCompleteBannerUiAction.ShowSnackBar -> CompletionAction.Notify(action.message)
        DayReadingCompleteBannerUiAction.Dismiss -> CompletionAction.Dismiss
    }

    private fun mapStudy(study: StudyCtaState): CompletedStudyState = when (study) {
        is StudyCtaState.FreeWithQuota -> CompletedStudyState(
            kind = CompletedStudyKind.Free,
            remainingFree = study.remaining,
            freeLimit = study.limit,
        )

        is StudyCtaState.FreeExhausted -> CompletedStudyState(
            kind = CompletedStudyKind.Exhausted,
            remainingFree = null,
            freeLimit = study.limit,
        )

        StudyCtaState.Pro -> CompletedStudyState(
            kind = CompletedStudyKind.Pro,
            remainingFree = null,
            freeLimit = null,
        )
    }

    private fun mapReminderOfferOrNull(offer: ReadingReminderOfferUiState): ReminderOfferState? = when (offer) {
        ReadingReminderOfferUiState.Hidden -> null

        is ReadingReminderOfferUiState.Offered -> ReminderOfferState(
            kind = ReminderOfferKind.Offered,
            time = offer.time,
        )

        is ReadingReminderOfferUiState.TurnedOn -> ReminderOfferState(
            kind = ReminderOfferKind.TurnedOn,
            time = offer.time,
        )

        ReadingReminderOfferUiState.NotAllowed -> ReminderOfferState(
            kind = ReminderOfferKind.NotAllowed,
            time = null,
        )
    }

    // Why: the study's button does nothing until the day is there, which has its label.
    private fun DayReadingCompleteUiState.toLabel(): String =
        (this as? DayReadingCompleteUiState.Loaded)?.passages?.let(getLabel).orEmpty()
}
