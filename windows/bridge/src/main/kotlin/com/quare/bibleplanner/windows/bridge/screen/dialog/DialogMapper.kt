package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.feature.addnotesfreewarning.presentation.model.AddNotesFreeWarningUiEvent
import com.quare.bibleplanner.feature.deletenotes.presentation.model.DeleteNotesUiEvent
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiAction
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiEvent
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiState
import com.quare.bibleplanner.feature.editplanstartdate.presentation.model.EditPlanStartDateUiEvent
import com.quare.bibleplanner.feature.editplanstartdate.presentation.model.EditPlanStartDateUiState
import com.quare.bibleplanner.windows.bridge.screen.toUtcDate
import com.quare.bibleplanner.windows.bridge.screen.toUtcMillis

internal class DialogMapper {
    fun mapStartDate(state: EditPlanStartDateUiState): StartDateState = StartDateState(
        initialDate = (state as? EditPlanStartDateUiState.Loaded)?.initialTimestamp?.toUtcDate()?.toString(),
    )

    fun mapStartDateEvent(event: StartDateEvent): EditPlanStartDateUiEvent = when (event) {
        is StartDateEvent.Save -> EditPlanStartDateUiEvent.OnDateSelected(event.date.toUtcMillis())
        StartDateEvent.Cancel -> EditPlanStartDateUiEvent.OnDismissDialog
    }

    fun mapDeleteProgressEvent(event: ConfirmationEvent): DeleteAllProgressUiEvent = when (event) {
        ConfirmationEvent.Confirm -> DeleteAllProgressUiEvent.OnConfirmDelete
        ConfirmationEvent.Cancel -> DeleteAllProgressUiEvent.OnCancel
    }

    fun mapDeleteProgressAction(action: DeleteAllProgressUiAction): ErrorAction = when (action) {
        DeleteAllProgressUiAction.ShowError -> ErrorAction.Failed
    }

    fun mapDeleteNotesEvent(event: ConfirmationEvent): DeleteNotesUiEvent = when (event) {
        ConfirmationEvent.Confirm -> DeleteNotesUiEvent.OnConfirmDelete
        ConfirmationEvent.Cancel -> DeleteNotesUiEvent.OnCancel
    }

    fun mapNotesLimit(route: AddNotesFreeWarningNavRoute): NotesLimitState = NotesLimitState(
        maxFreeNotesAmount = route.maxFreeNotesAmount,
        type = route.type.name,
    )

    fun mapNotesLimitEvent(event: ConfirmationEvent): AddNotesFreeWarningUiEvent = when (event) {
        ConfirmationEvent.Confirm -> AddNotesFreeWarningUiEvent.OnSubscribeToPro
        ConfirmationEvent.Cancel -> AddNotesFreeWarningUiEvent.OnCancel
    }

    fun mapDeleteProgress(state: DeleteAllProgressUiState): DeleteProgressState = DeleteProgressState(
        status = when (state) {
            is DeleteAllProgressUiState.Idle -> DeleteProgressStatus.Asking
            DeleteAllProgressUiState.Loading -> DeleteProgressStatus.Deleting
            DeleteAllProgressUiState.Success -> DeleteProgressStatus.Deleted
        },
        isSignedIn = (state as? DeleteAllProgressUiState.Idle)?.isSignedIn,
    )
}
