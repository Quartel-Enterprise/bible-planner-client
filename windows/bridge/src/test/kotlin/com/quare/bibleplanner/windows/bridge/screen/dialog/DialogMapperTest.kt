package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningType
import com.quare.bibleplanner.feature.addnotesfreewarning.presentation.model.AddNotesFreeWarningUiEvent
import com.quare.bibleplanner.feature.congrats.presentation.model.CongratsUiEvent
import com.quare.bibleplanner.feature.deletenotes.presentation.model.DeleteNotesUiEvent
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiAction
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiEvent
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiState
import com.quare.bibleplanner.feature.editplanstartdate.presentation.model.EditPlanStartDateUiEvent
import com.quare.bibleplanner.feature.editplanstartdate.presentation.model.EditPlanStartDateUiState
import com.quare.bibleplanner.feature.inappupdate.presentation.model.InAppUpdateUiEvent
import com.quare.bibleplanner.feature.inappupdate.presentation.model.InAppUpdateUiState
import com.quare.bibleplanner.feature.paywallteaser.presentation.model.PaywallTeaserUiEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class DialogMapperTest {
    private val mapper = DialogMapper()

    @Test
    fun `GIVEN a start date that loads WHEN mapping it THEN there is no date`() {
        // Given
        val uiState = EditPlanStartDateUiState.Loading

        // When
        val state = mapper.mapStartDate(uiState)

        // Then
        assertNull(state.initialDate)
    }

    @Test
    fun `GIVEN the first and the last minute of a UTC day WHEN mapping the start date THEN both are that day`() {
        // Given
        val uiStates = listOf(DECEMBER_25_MILLIS, DECEMBER_26_MILLIS - 1).map(EditPlanStartDateUiState::Loaded)

        // When
        val dates = uiStates.map { uiState -> mapper.mapStartDate(uiState).initialDate }

        // Then
        assertEquals(listOf<String?>("2026-12-25", "2026-12-25"), dates)
    }

    @Test
    fun `GIVEN a picked date and a cancel WHEN mapping THEN saves the UTC midnight and dismisses the dialog`() {
        // Given
        val events = listOf(
            StartDateEvent.Save(
                LocalDate(
                    year = 2026,
                    month = Month.DECEMBER,
                    day = 25,
                ),
            ),
            StartDateEvent.Cancel,
        )

        // When
        val uiEvents = events.map(mapper::mapStartDateEvent)

        // Then
        assertEquals(
            listOf(
                EditPlanStartDateUiEvent.OnDateSelected(DECEMBER_25_MILLIS),
                EditPlanStartDateUiEvent.OnDismissDialog,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN every step of a deletion WHEN mapping it THEN says who is signed in only while asking`() {
        // Given
        val uiStates = listOf(
            DeleteAllProgressUiState.Idle(isSignedIn = true),
            DeleteAllProgressUiState.Idle(isSignedIn = false),
            DeleteAllProgressUiState.Loading,
            DeleteAllProgressUiState.Success,
        )

        // When
        val states = uiStates.map(mapper::mapDeleteProgress)

        // Then
        assertEquals(
            listOf(
                DeleteProgressState(
                    status = DeleteProgressStatus.Asking,
                    isSignedIn = true,
                ),
                DeleteProgressState(
                    status = DeleteProgressStatus.Asking,
                    isSignedIn = false,
                ),
                DeleteProgressState(
                    status = DeleteProgressStatus.Deleting,
                    isSignedIn = null,
                ),
                DeleteProgressState(
                    status = DeleteProgressStatus.Deleted,
                    isSignedIn = null,
                ),
            ),
            states,
        )
    }

    @Test
    fun `GIVEN a confirm and a cancel WHEN mapping the answer about the progress THEN deletes it and cancels`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val uiEvents = events.map(mapper::mapDeleteProgressEvent)

        // Then
        assertEquals(listOf(DeleteAllProgressUiEvent.OnConfirmDelete, DeleteAllProgressUiEvent.OnCancel), uiEvents)
    }

    @Test
    fun `GIVEN a deletion of the progress that fails WHEN mapping its action THEN reports the failure`() {
        // Given
        val uiAction = DeleteAllProgressUiAction.ShowError

        // When
        val action = mapper.mapDeleteProgressAction(uiAction)

        // Then
        assertEquals(ErrorAction.Failed, action)
    }

    @Test
    fun `GIVEN a confirm and a cancel WHEN mapping the answer about the notes THEN deletes them and cancels`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val uiEvents = events.map(mapper::mapDeleteNotesEvent)

        // Then
        assertEquals(listOf(DeleteNotesUiEvent.OnConfirmDelete, DeleteNotesUiEvent.OnCancel), uiEvents)
    }

    @Test
    fun `GIVEN a confirm and a cancel WHEN mapping the answer about the limit THEN subscribes to Pro and cancels`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val uiEvents = events.map(mapper::mapNotesLimitEvent)

        // Then
        assertEquals(listOf(AddNotesFreeWarningUiEvent.OnSubscribeToPro, AddNotesFreeWarningUiEvent.OnCancel), uiEvents)
    }

    @Test
    fun `GIVEN a confirm and a cancel WHEN mapping the answer about the Pro limit THEN subscribes and dismisses`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val uiEvents = events.map(mapper::mapProLimitEvent)

        // Then
        assertEquals(listOf(PaywallTeaserUiEvent.OnSubscribeClick, PaywallTeaserUiEvent.OnDismiss), uiEvents)
    }

    @Test
    fun `GIVEN a confirm and a cancel WHEN mapping the answer to the congrats THEN starts exploring and dismisses`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val uiEvents = events.map(mapper::mapCongratsEvent)

        // Then
        assertEquals(listOf(CongratsUiEvent.OnStartExploring, CongratsUiEvent.OnDismiss), uiEvents)
    }

    @Test
    fun `GIVEN the notes limit of a day and of a verse WHEN mapping it THEN keeps the maximum and names the type`() {
        // Given
        val routes = listOf(
            AddNotesFreeWarningNavRoute(
                maxFreeNotesAmount = 3,
                type = AddNotesFreeWarningType.DAY,
            ),
            AddNotesFreeWarningNavRoute(
                maxFreeNotesAmount = 5,
                type = AddNotesFreeWarningType.VERSE,
            ),
        )

        // When
        val states = routes.map(mapper::mapNotesLimit)

        // Then
        assertEquals(
            listOf(
                NotesLimitState(
                    maxFreeNotesAmount = 3,
                    type = "DAY",
                ),
                NotesLimitState(
                    maxFreeNotesAmount = 5,
                    type = "VERSE",
                ),
            ),
            states,
        )
    }

    @Test
    fun `GIVEN an update with and without a version WHEN mapping the prompt THEN gives the version or none`() {
        // Given
        val uiStates = listOf("2.18.0", null).map(::InAppUpdateUiState)

        // When
        val states = uiStates.map(mapper::mapInAppUpdate)

        // Then
        assertEquals(listOf("2.18.0", null).map(::InAppUpdateState), states)
    }

    @Test
    fun `GIVEN a confirm and a cancel WHEN mapping the answer about the update THEN updates and dismisses`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val uiEvents = events.map(mapper::mapInAppUpdateEvent)

        // Then
        assertEquals(listOf(InAppUpdateUiEvent.OnUpdateClick, InAppUpdateUiEvent.OnDismiss), uiEvents)
    }

    private companion object {
        const val DECEMBER_25_MILLIS = 1_798_156_800_000L
        const val DECEMBER_26_MILLIS = 1_798_243_200_000L
    }
}
