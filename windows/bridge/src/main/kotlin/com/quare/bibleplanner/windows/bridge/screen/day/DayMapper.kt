package com.quare.bibleplanner.windows.bridge.screen.day

import com.quare.bibleplanner.core.date.toTimestampUTC
import com.quare.bibleplanner.core.date.toUtcDate
import com.quare.bibleplanner.feature.day.presentation.model.DatePickerUiState
import com.quare.bibleplanner.feature.day.presentation.model.DatePresentationModel
import com.quare.bibleplanner.feature.day.presentation.model.DayPassageRow
import com.quare.bibleplanner.feature.day.presentation.model.DayUiAction
import com.quare.bibleplanner.feature.day.presentation.model.DayUiEvent
import com.quare.bibleplanner.feature.day.presentation.model.DayUiState
import kotlinx.datetime.LocalDateTime

internal class DayMapper {
    fun mapState(state: DayUiState): DayScreenState = DayScreenState(
        loaded = (state as? DayUiState.Loaded)?.let(::mapLoaded),
    )

    /*
     * Why: an event may need more than one step of the ViewModel, or none: a row the state no longer has changes
     * nothing.
     */
    fun mapEvent(
        event: DayEvent,
        state: DayUiState,
    ): List<DayUiEvent> {
        val loaded = state as? DayUiState.Loaded
        return when (event) {
            is DayEvent.TogglePassageRead -> listOfNotNull(
                loaded?.passageRows?.getOrNull(event.index)?.let { row ->
                    DayUiEvent.OnChapterCheckboxClick(row.toggleStrategy)
                },
            )

            is DayEvent.OpenPassage -> listOfNotNull(
                loaded?.passageRows?.getOrNull(event.index)?.let { row ->
                    DayUiEvent.OnChapterClick(row.clickStrategy)
                },
            )

            DayEvent.ToggleDayRead -> listOf(DayUiEvent.OnDayReadToggle)

            DayEvent.EditDate -> listOf(DayUiEvent.OnEditDateClick)

            DayEvent.DismissDate -> listOf(DayUiEvent.OnDismissPicker)

            is DayEvent.SaveDate -> loaded?.let { mapSaveDate(event, loaded) }.orEmpty()

            is DayEvent.ChangeNotes -> listOf(DayUiEvent.OnNotesChanged(event.notes))

            DayEvent.FocusNotes -> listOf(DayUiEvent.OnNotesFocus)

            DayEvent.ClearNotes -> listOf(DayUiEvent.OnNotesClear)

            DayEvent.AskAi -> listOf(DayUiEvent.OnAskAiClick)

            DayEvent.Back -> listOf(DayUiEvent.OnBackClick)
        }
    }

    fun mapAction(action: DayUiAction): DayAction = when (action) {
        is DayUiAction.ShowSnackBar -> DayAction.Message(action.message.name)
        is DayUiAction.ShowSnackBarText -> DayAction.Text(action.message)
        DayUiAction.ClearFocus -> DayAction.ClearFocus
    }

    // Why: a date the editor doesn't take closes it, or the app would wait for an answer to a save that never happens.
    private fun mapSaveDate(
        event: DayEvent.SaveDate,
        loaded: DayUiState.Loaded,
    ): List<DayUiEvent> {
        val dateMillis = event.date.toTimestampUTC()
        if (!loaded.datePickerUiState.selectableDates.isSelectableDate(
                dateMillis,
            )
        ) {
            return listOf(DayUiEvent.OnDismissPicker)
        }
        if (event.hour !in 0..23 || event.minute !in 0..59) return listOf(DayUiEvent.OnDismissPicker)
        return listOf(
            DayUiEvent.OnDateSelected(dateMillis),
            DayUiEvent.OnEditReadDate(
                hour = event.hour,
                minute = event.minute,
            ),
        )
    }

    private fun mapLoaded(state: DayUiState.Loaded): LoadedDayState = LoadedDayState(
        dayIndex = state.dayIndex,
        weekNumber = state.weekNumber,
        isRead = state.day.isRead,
        plannedReadDate = state.day.plannedReadDate?.toString(),
        readDate = state.formattedReadDate?.let(::mapReadDateOrNull),
        completedPassagesCount = state.completedPassagesCount,
        totalPassagesCount = state.totalPassagesCount,
        notes = state.day.notes.orEmpty(),
        passages = state.passageRows.map(::mapRow),
        datePicker = state.datePickerUiState.takeIf { picker -> picker.visiblePicker != null }?.let(::mapPicker),
    )

    private fun mapRow(row: DayPassageRow): PassageRowState = PassageRowState(
        bookId = row.passage.bookId.name,
        chapterNumber = row.chapter?.number,
        startVerse = row.chapter?.startVerse,
        endVerse = row.chapter?.endVerse,
        isRead = row.isRead,
    )

    private fun mapPicker(picker: DatePickerUiState): DatePickerState = DatePickerState(
        initialDate = picker.initialTimestamp.toUtcDate().toString(),
        initialHour = picker.initialHour,
        initialMinute = picker.initialMinute,
        latestDate = picker.selectableDates.latestSelectableDate.toString(),
    )

    // Why: the presentation model keeps the hour and minute as padded text; one that isn't a number has no date.
    private fun mapReadDateOrNull(date: DatePresentationModel): String? {
        val hour = date.hour.toIntOrNull() ?: return null
        val minute = date.minute.toIntOrNull() ?: return null
        return LocalDateTime(
            year = date.year,
            month = date.month,
            day = date.day,
            hour = hour,
            minute = minute,
        ).toString()
    }
}
