package com.quare.bibleplanner.windows.bridge.screen.day

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.feature.day.domain.EditDaySelectableDates
import com.quare.bibleplanner.feature.day.domain.model.ChapterClickStrategy
import com.quare.bibleplanner.feature.day.domain.model.UpdateReadStatusOfPassageStrategy
import com.quare.bibleplanner.feature.day.presentation.model.DatePickerUiState
import com.quare.bibleplanner.feature.day.presentation.model.DatePresentationModel
import com.quare.bibleplanner.feature.day.presentation.model.DayMessage
import com.quare.bibleplanner.feature.day.presentation.model.DayUiAction
import com.quare.bibleplanner.feature.day.presentation.model.DayUiEvent
import com.quare.bibleplanner.feature.day.presentation.model.DayUiState
import com.quare.bibleplanner.feature.day.presentation.model.PickerType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class DayMapperTest {
    private val mapper = DayMapper()
    private val latestDate = LocalDate(
        year = 2026,
        month = Month.DECEMBER,
        day = 27,
    )
    private val saveDate = DayEvent.SaveDate(
        date = LocalDate(
            year = 2026,
            month = Month.DECEMBER,
            day = 26,
        ),
        hour = 7,
        minute = 5,
    )

    @Test
    fun `GIVEN a day that loads WHEN mapping the state THEN nothing is loaded`() {
        // Given
        val state = DayUiState.Loading

        // When
        val screenState = mapper.mapState(state)

        // Then
        assertNull(screenState.loaded)
    }

    @Test
    fun `GIVEN a loaded day WHEN mapping the state THEN gets its plain values`() {
        // Given
        val state = loaded(
            notes = "A note",
            readDate = readDate(),
        )

        // When
        val screenState = mapper.mapState(state)

        // Then
        assertEquals(
            LoadedDayState(
                dayIndex = 9,
                weekNumber = 2,
                isRead = true,
                plannedReadDate = "2026-12-25",
                readDate = "2026-12-26T07:05",
                completedPassagesCount = 1,
                totalPassagesCount = 2,
                notes = "A note",
                passages = listOf(
                    PassageRowState(
                        bookId = "GEN",
                        chapterNumber = 3,
                        startVerse = 1,
                        endVerse = 17,
                        isRead = true,
                    ),
                    PassageRowState(
                        bookId = "GEN",
                        chapterNumber = 4,
                        startVerse = null,
                        endVerse = null,
                        isRead = false,
                    ),
                    PassageRowState(
                        bookId = "OBA",
                        chapterNumber = null,
                        startVerse = null,
                        endVerse = null,
                        isRead = true,
                    ),
                ),
                datePicker = null,
            ),
            screenState.loaded,
        )
    }

    @Test
    fun `GIVEN a day without dates or notes WHEN mapping the state THEN the dates are null and the notes empty`() {
        // Given
        val state = loaded(
            plannedReadDate = null,
            readDate = null,
            notes = null,
        )

        // When
        val day = assertNotNull(mapper.mapState(state).loaded)

        // Then
        assertNull(day.plannedReadDate)
        assertNull(day.readDate)
        assertEquals("", day.notes)
    }

    @Test
    fun `GIVEN a day read at midnight WHEN mapping the state THEN the read date still has its time`() {
        // Given
        val state = loaded(
            readDate = readDate(
                hour = "00",
                minute = "00",
            ),
        )

        // When
        val day = mapper.mapState(state).loaded

        // Then
        assertEquals("2026-12-26T00:00", day?.readDate)
    }

    @Test
    fun `GIVEN an hour or a minute that is no number WHEN mapping the state THEN there is no read date`() {
        // Given
        val states = listOf(
            loaded(readDate = readDate(hour = "--")),
            loaded(readDate = readDate(minute = "")),
        )

        // When
        val days = states.map { state -> assertNotNull(mapper.mapState(state).loaded) }

        // Then
        assertEquals(listOf<String?>(null, null), days.map(LoadedDayState::readDate))
    }

    @Test
    fun `GIVEN the date step and the time step WHEN mapping the state THEN both show the same editor`() {
        // Given
        val states = PickerType.entries.map { picker -> loaded(visiblePicker = picker) }

        // When
        val pickers = states.map { state -> mapper.mapState(state).loaded?.datePicker }

        // Then
        val expected = DatePickerState(
            initialDate = "2026-12-26",
            initialHour = 7,
            initialMinute = 5,
            latestDate = "2026-12-27",
        )
        assertEquals(listOf<DatePickerState?>(expected, expected), pickers)
    }

    @Test
    fun `GIVEN the first and the last minute of a UTC day WHEN mapping the state THEN both are that day`() {
        // Given
        val states = listOf(DECEMBER_26_MILLIS, DECEMBER_27_MILLIS - 1).map { timestamp ->
            loaded(
                visiblePicker = PickerType.DATE,
                initialTimestamp = timestamp,
            )
        }

        // When
        val dates = states.map { state ->
            mapper
                .mapState(state)
                .loaded
                ?.datePicker
                ?.initialDate
        }

        // Then
        assertEquals(listOf<String?>("2026-12-26", "2026-12-26"), dates)
    }

    @Test
    fun `GIVEN chapter rows and a whole book WHEN toggling each THEN uses the strategy of that row`() {
        // Given
        val state = loaded()

        // When
        val events = (0..2).flatMap { index ->
            mapper.mapEvent(
                event = DayEvent.TogglePassageRead(index),
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<DayUiEvent>(
                DayUiEvent.OnChapterCheckboxClick(
                    UpdateReadStatusOfPassageStrategy.Chapter(
                        passageIndex = 0,
                        chapterIndex = 0,
                    ),
                ),
                DayUiEvent.OnChapterCheckboxClick(
                    UpdateReadStatusOfPassageStrategy.Chapter(
                        passageIndex = 0,
                        chapterIndex = 1,
                    ),
                ),
                DayUiEvent.OnChapterCheckboxClick(UpdateReadStatusOfPassageStrategy.EntireBook(passageIndex = 1)),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN chapter rows and a whole book WHEN opening each THEN uses the strategy of that row`() {
        // Given
        val state = loaded()

        // When
        val events = (0..2).flatMap { index ->
            mapper.mapEvent(
                event = DayEvent.OpenPassage(index),
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<DayUiEvent>(
                DayUiEvent.OnChapterClick(
                    ChapterClickStrategy.NavigateToChapter(
                        bookId = BookId.GEN,
                        isChapterRead = false,
                        chapterNumber = 3,
                    ),
                ),
                DayUiEvent.OnChapterClick(
                    ChapterClickStrategy.NavigateToChapter(
                        bookId = BookId.GEN,
                        isChapterRead = false,
                        chapterNumber = 4,
                    ),
                ),
                DayUiEvent.OnChapterClick(
                    ChapterClickStrategy.NavigateToFirstChapterOfTheBook(
                        bookId = BookId.OBA,
                        isChapterRead = true,
                    ),
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN an index without a row WHEN toggling or opening it THEN nothing happens`() {
        // Given
        val state = loaded()
        val dayEvents = listOf(-1, 3).flatMap { index ->
            listOf(DayEvent.TogglePassageRead(index), DayEvent.OpenPassage(index))
        }

        // When
        val events = dayEvents.flatMap { event ->
            mapper.mapEvent(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a day that loads WHEN toggling or opening a passage or saving a date THEN nothing happens`() {
        // Given
        val dayEvents = listOf(
            DayEvent.TogglePassageRead(index = 0),
            DayEvent.OpenPassage(index = 0),
            saveDate,
        )

        // When
        val events = dayEvents.flatMap { event ->
            mapper.mapEvent(
                event = event,
                state = DayUiState.Loading,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a loaded day WHEN saving a date THEN sends the date and then the time`() {
        // Given
        val state = loaded(visiblePicker = PickerType.DATE)

        // When
        val events = mapper.mapEvent(
            event = saveDate,
            state = state,
        )

        // Then
        assertEquals(
            listOf(
                DayUiEvent.OnDateSelected(DECEMBER_26_MILLIS),
                DayUiEvent.OnEditReadDate(
                    hour = 7,
                    minute = 5,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN the latest selectable date WHEN saving it and the day after THEN the later one closes the editor`() {
        // Given
        val dayAfter = LocalDate(
            year = 2026,
            month = Month.DECEMBER,
            day = 28,
        )

        // When
        val (latestEvents, laterEvents) = listOf(latestDate, dayAfter).map { date ->
            mapper.mapEvent(
                event = saveDate.copy(date = date),
                state = loaded(visiblePicker = PickerType.DATE),
            )
        }

        // Then
        assertEquals(DayUiEvent.OnDateSelected(DECEMBER_27_MILLIS), latestEvents.first())
        assertEquals(listOf<DayUiEvent>(DayUiEvent.OnDismissPicker), laterEvents)
    }

    @Test
    fun `GIVEN times no clock shows WHEN saving them THEN each closes the editor`() {
        // Given
        val saves = listOf(
            saveDate.copy(hour = -1),
            saveDate.copy(hour = 24),
            saveDate.copy(minute = -1),
            saveDate.copy(minute = 60),
        )

        // When
        val events = saves.flatMap { event ->
            mapper.mapEvent(
                event = event,
                state = loaded(visiblePicker = PickerType.DATE),
            )
        }

        // Then
        assertEquals(saves.map { DayUiEvent.OnDismissPicker }, events)
    }

    @Test
    fun `GIVEN the first and the last minute of a day WHEN saving them THEN both are taken`() {
        // Given
        val saves = listOf(
            saveDate.copy(
                hour = 0,
                minute = 0,
            ),
            saveDate.copy(
                hour = 23,
                minute = 59,
            ),
        )

        // When
        val times = saves.map { event ->
            mapper
                .mapEvent(
                    event = event,
                    state = loaded(visiblePicker = PickerType.DATE),
                ).last()
        }

        // Then
        assertEquals(
            listOf<DayUiEvent>(
                DayUiEvent.OnEditReadDate(
                    hour = 0,
                    minute = 0,
                ),
                DayUiEvent.OnEditReadDate(
                    hour = 23,
                    minute = 59,
                ),
            ),
            times,
        )
    }

    @Test
    fun `GIVEN the events of a single step WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val dayEvents = listOf(
            DayEvent.ToggleDayRead,
            DayEvent.EditDate,
            DayEvent.DismissDate,
            DayEvent.ChangeNotes("A note"),
            DayEvent.FocusNotes,
            DayEvent.ClearNotes,
            DayEvent.AskAi,
            DayEvent.Back,
        )

        // When
        val events = dayEvents.map { event ->
            mapper.mapEvent(
                event = event,
                state = loaded(),
            )
        }

        // Then
        assertEquals(
            listOf(
                DayUiEvent.OnDayReadToggle,
                DayUiEvent.OnEditDateClick,
                DayUiEvent.OnDismissPicker,
                DayUiEvent.OnNotesChanged("A note"),
                DayUiEvent.OnNotesFocus,
                DayUiEvent.OnNotesClear,
                DayUiEvent.OnAskAiClick,
                DayUiEvent.OnBackClick,
            ).map { event -> listOf(event) },
            events,
        )
    }

    @Test
    fun `GIVEN every action WHEN mapping THEN keeps the name of a message and the text of a written one`() {
        // Given
        val uiActions = listOf(
            DayUiAction.ShowSnackBar(DayMessage.NOTHING_TO_DELETE),
            DayUiAction.ShowSnackBarText("Something went wrong"),
            DayUiAction.ClearFocus,
        )

        // When
        val actions = uiActions.map(mapper::mapAction)

        // Then
        assertEquals(
            listOf(
                DayAction.Message("NOTHING_TO_DELETE"),
                DayAction.Text("Something went wrong"),
                DayAction.ClearFocus,
            ),
            actions,
        )
    }

    private fun readDate(
        hour: String = "07",
        minute: String = "05",
    ): DatePresentationModel = DatePresentationModel(
        day = 26,
        month = Month.DECEMBER,
        year = 2026,
        minute = minute,
        hour = hour,
    )

    private fun loaded(
        plannedReadDate: LocalDate? = LocalDate(
            year = 2026,
            month = Month.DECEMBER,
            day = 25,
        ),
        readDate: DatePresentationModel? = null,
        notes: String? = null,
        visiblePicker: PickerType? = null,
        initialTimestamp: Long = DECEMBER_26_MILLIS,
    ): DayUiState.Loaded = DayUiState.Loaded(
        day = DayModel(
            number = 2,
            passages = listOf(
                PassageModel(
                    bookId = BookId.GEN,
                    chapters = listOf(
                        ChapterModel(
                            number = 3,
                            startVerse = 1,
                            endVerse = 17,
                            bookId = BookId.GEN,
                        ),
                        ChapterModel(
                            number = 4,
                            startVerse = null,
                            endVerse = null,
                            bookId = BookId.GEN,
                        ),
                    ),
                    isRead = false,
                    chapterRanges = "3-4",
                ),
                PassageModel(
                    bookId = BookId.OBA,
                    chapters = emptyList(),
                    isRead = true,
                    chapterRanges = null,
                ),
            ),
            isRead = true,
            totalVerses = 10,
            readVerses = 5,
            readTimestamp = null,
            plannedReadDate = plannedReadDate,
            notes = notes,
            isToday = false,
        ),
        weekNumber = 2,
        dayRoute = DayNavRoute(
            dayNumber = 2,
            weekNumber = 2,
            readingPlanType = "BOOKS",
        ),
        datePickerUiState = DatePickerUiState(
            visiblePicker = visiblePicker,
            selectedDateMillis = null,
            selectedLocalDate = null,
            selectableDates = EditDaySelectableDates(latestDate),
            initialTimestamp = initialTimestamp,
            initialHour = 7,
            initialMinute = 5,
        ),
        formattedReadDate = readDate,
        chapterReadStatus = mapOf((0 to 0) to true),
        completedPassagesCount = 1,
        totalPassagesCount = 2,
    )

    private companion object {
        const val DECEMBER_26_MILLIS = 1_798_243_200_000L
        const val DECEMBER_27_MILLIS = 1_798_329_600_000L
    }
}
