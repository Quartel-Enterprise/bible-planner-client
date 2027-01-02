package com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model

import kotlinx.datetime.LocalTime

sealed interface ReadingReminderOfferUiState {
    data object Hidden : ReadingReminderOfferUiState

    data class Offered(
        val time: LocalTime,
    ) : ReadingReminderOfferUiState

    data class TurnedOn(
        val time: LocalTime,
    ) : ReadingReminderOfferUiState

    // Why: accepted, but the system was told not to allow the notifications.
    data object NotAllowed : ReadingReminderOfferUiState
}
