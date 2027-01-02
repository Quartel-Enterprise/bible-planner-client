package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.DayTimingState
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.dayreadingcomplete.domain.model.StudyCtaState
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteBannerUiAction
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteBannerUiEvent
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteMessage
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiAction
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiEvent
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiState
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.ReadingReminderOfferUiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class CompletionMapperTest {
    private val mapper = CompletionMapper(
        getLabel = { passages -> passages.joinToString { passage -> passage.bookId.name } },
    )
    private val plannedReadDate = LocalDate.parse("2026-12-25")
    private val events = listOf(
        CompletionEvent.OpenStudy,
        CompletionEvent.NeverShowAgain,
        CompletionEvent.AcceptReminder,
        CompletionEvent.DeclineReminder,
        CompletionEvent.Close,
    )

    @Test
    fun `GIVEN a day that loads WHEN mapping the state THEN there is no day`() {
        // Given
        val state = DayReadingCompleteUiState.Loading

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(CompletionState(day = null), mapped)
    }

    @Test
    fun `GIVEN a loaded day whose study loads WHEN mapping the state THEN has all but the study`() {
        // Given
        val state = loaded(ctaState = Loadable.Loading)

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            CompletionState(
                day = CompletedDayState(
                    timing = DayTimingState.OVERDUE,
                    plannedReadDate = plannedReadDate,
                    reading = "GEN, EXO",
                    chapterCount = 3,
                    study = null,
                    reminderOffer = null,
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN each timing WHEN mapping the state THEN the day has it`() {
        // Given
        val states = DayTimingState.entries.map { timing -> loaded(timing = timing) }

        // When
        val timings = states.map { state -> mapper.mapState(state).day?.timing }

        // Then
        assertEquals(
            listOf<DayTimingState?>(DayTimingState.ON_TIME, DayTimingState.OVERDUE, DayTimingState.EARLY),
            timings,
        )
    }

    @Test
    fun `GIVEN a day without a planned date WHEN mapping the state THEN the date is null`() {
        // Given
        val state = loaded(plannedReadDate = null)

        // When
        val day = mapper.mapState(state).day

        // Then
        assertNotNull(day)
        assertNull(day.plannedReadDate)
    }

    @Test
    fun `GIVEN each offer of the study WHEN mapping the state THEN has only the numbers that count`() {
        // Given
        val states = listOf(
            StudyCtaState.FreeWithQuota(
                remaining = 2,
                limit = 3,
            ),
            StudyCtaState.FreeExhausted(
                limit = 3,
                isRewardedUnlockOffered = true,
                rewardedRemainingToday = 1,
            ),
            StudyCtaState.Pro,
        ).map { cta -> loaded(ctaState = Loadable.Loaded(cta)) }

        // When
        val studies = states.map { state -> mapper.mapState(state).day?.study }

        // Then
        assertEquals(
            listOf<CompletedStudyState?>(
                CompletedStudyState(
                    kind = CompletedStudyKind.Free,
                    remainingFree = 2,
                    freeLimit = 3,
                ),
                CompletedStudyState(
                    kind = CompletedStudyKind.Exhausted,
                    remainingFree = null,
                    freeLimit = 3,
                ),
                CompletedStudyState(
                    kind = CompletedStudyKind.Pro,
                    remainingFree = null,
                    freeLimit = null,
                ),
            ),
            studies,
        )
    }

    @Test
    fun `GIVEN each offer of the reminder WHEN mapping the state THEN has the time only when one comes`() {
        // Given
        val states = listOf(
            ReadingReminderOfferUiState.Hidden,
            ReadingReminderOfferUiState.Offered(LocalTime.parse("08:30")),
            ReadingReminderOfferUiState.TurnedOn(LocalTime.parse("21:05")),
            ReadingReminderOfferUiState.NotAllowed,
        ).map { offer -> loaded(reminderOffer = offer) }

        // When
        val days = states.map { state -> mapper.mapState(state).day }

        // Then
        assertEquals(
            listOf(
                null,
                ReminderOfferState(
                    kind = ReminderOfferKind.Offered,
                    time = LocalTime.parse("08:30"),
                ),
                ReminderOfferState(
                    kind = ReminderOfferKind.TurnedOn,
                    time = LocalTime.parse("21:05"),
                ),
                ReminderOfferState(
                    kind = ReminderOfferKind.NotAllowed,
                    time = null,
                ),
            ),
            days.map { day -> assertNotNull(day).reminderOffer },
        )
    }

    @Test
    fun `GIVEN a loaded day WHEN mapping the dialog events THEN each has its own and the study has the reading`() {
        // Given
        val state = loaded()

        // When
        val mapped = events.map { event ->
            mapper.mapDialogEvent(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf(
                DayReadingCompleteUiEvent.OnCtaClick("GEN, EXO"),
                DayReadingCompleteUiEvent.OnNeverShowAgainClick,
                DayReadingCompleteUiEvent.OnReminderAcceptClick,
                DayReadingCompleteUiEvent.OnReminderDeclineClick,
                DayReadingCompleteUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a loaded day WHEN mapping the banner events THEN there is none for what only the dialog offers`() {
        // Given
        val state = loaded()

        // When
        val mapped = events.map { event ->
            mapper.mapBannerEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf(
                DayReadingCompleteBannerUiEvent.OnCtaClick("GEN, EXO"),
                null,
                null,
                null,
                DayReadingCompleteBannerUiEvent.OnDismissClick,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a day that loads WHEN opening its study from the dialog THEN the reading is empty`() {
        // Given
        val state = DayReadingCompleteUiState.Loading

        // When
        val mapped = mapper.mapDialogEvent(
            event = CompletionEvent.OpenStudy,
            state = state,
        )

        // Then
        assertEquals(DayReadingCompleteUiEvent.OnCtaClick(""), mapped)
    }

    @Test
    fun `GIVEN a day that loads WHEN opening its study from the banner THEN the reading is empty`() {
        // Given
        val state = DayReadingCompleteUiState.Loading

        // When
        val mapped = mapper.mapBannerEventOrNull(
            event = CompletionEvent.OpenStudy,
            state = state,
        )

        // Then
        assertEquals(DayReadingCompleteBannerUiEvent.OnCtaClick(""), mapped)
    }

    @Test
    fun `GIVEN each message of the dialog WHEN mapping the actions THEN crosses as a notice`() {
        // Given
        val actions = DayReadingCompleteMessage.entries.map(DayReadingCompleteUiAction::ShowSnackBar)

        // When
        val mapped = actions.map(mapper::mapDialogAction)

        // Then
        assertEquals(
            listOf<CompletionAction>(
                CompletionAction.Notify(DayReadingCompleteMessage.OFFLINE),
                CompletionAction.Notify(DayReadingCompleteMessage.NEVER_SHOW_CONFIRMATION),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the actions of the banner WHEN mapping them THEN crosses the message and the dismissal`() {
        // Given
        val actions = listOf(
            DayReadingCompleteBannerUiAction.ShowSnackBar(DayReadingCompleteMessage.OFFLINE),
            DayReadingCompleteBannerUiAction.Dismiss,
        )

        // When
        val mapped = actions.map(mapper::mapBannerAction)

        // Then
        assertEquals(
            listOf(
                CompletionAction.Notify(DayReadingCompleteMessage.OFFLINE),
                CompletionAction.Dismiss,
            ),
            mapped,
        )
    }

    private fun loaded(
        timing: DayTimingState = DayTimingState.OVERDUE,
        plannedReadDate: LocalDate? = this.plannedReadDate,
        ctaState: Loadable<StudyCtaState> = Loadable.Loaded(StudyCtaState.Pro),
        reminderOffer: ReadingReminderOfferUiState = ReadingReminderOfferUiState.Hidden,
    ): DayReadingCompleteUiState = DayReadingCompleteUiState.Loaded(
        timing = timing,
        plannedReadDate = plannedReadDate,
        passages = listOf(BookId.GEN, BookId.EXO).map { bookId ->
            PassageModel(
                bookId = bookId,
                chapters = emptyList(),
                isRead = true,
                chapterRanges = null,
            )
        },
        chapterCount = 3,
        ctaState = ctaState,
        language = Language.ENGLISH,
        reminderOffer = reminderOffer,
    )
}
