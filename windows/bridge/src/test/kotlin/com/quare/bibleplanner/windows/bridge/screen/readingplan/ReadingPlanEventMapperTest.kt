package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.feature.readingplan.presentation.model.OverflowOption
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadingPlanEventMapperTest {
    private val mapper = ReadingPlanEventMapper()

    @Test
    fun `GIVEN every event WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val events = listOf(
            ReadingPlanEvent.SelectPlan(ReadingPlanType.BOOKS),
            ReadingPlanEvent.SelectPlan(ReadingPlanType.CHRONOLOGICAL),
            ReadingPlanEvent.ToggleWeek(weekNumber = 3),
            ReadingPlanEvent.ToggleDayRead(
                weekNumber = 1,
                dayNumber = 2,
            ),
            ReadingPlanEvent.ToggleUpcoming,
            ReadingPlanEvent.ToggleCompleted,
            ReadingPlanEvent.SkipToToday,
            ReadingPlanEvent.ScrollToWeekCompleted,
            ReadingPlanEvent.FlashCompleted,
            ReadingPlanEvent.OpenDay(
                weekNumber = 1,
                dayNumber = 2,
            ),
            ReadingPlanEvent.ResumeReading(
                weekNumber = 1,
                dayNumber = 2,
            ),
            ReadingPlanEvent.OpenOptions,
            ReadingPlanEvent.DismissOptions,
            ReadingPlanEvent.EditStartDate,
            ReadingPlanEvent.DeleteProgress,
        )

        // When
        val uiEvents = events.map(mapper::map)

        // Then
        assertEquals(
            listOf(
                ReadingPlanUiEvent.OnPlanClick(ReadingPlanType.BOOKS),
                ReadingPlanUiEvent.OnPlanClick(ReadingPlanType.CHRONOLOGICAL),
                ReadingPlanUiEvent.OnWeekExpandClick(weekNumber = 3),
                ReadingPlanUiEvent.OnDayReadClick(
                    dayNumber = 2,
                    weekNumber = 1,
                ),
                ReadingPlanUiEvent.OnToggleUpcomingExpanded,
                ReadingPlanUiEvent.OnToggleCompletedExpanded,
                ReadingPlanUiEvent.OnSkipToTodayClick,
                ReadingPlanUiEvent.OnScrollToWeekCompleted,
                ReadingPlanUiEvent.OnFlashCompleted,
                ReadingPlanUiEvent.OnDayClick(
                    dayNumber = 2,
                    weekNumber = 1,
                ),
                ReadingPlanUiEvent.OnResumeReadingClick(
                    dayNumber = 2,
                    weekNumber = 1,
                ),
                ReadingPlanUiEvent.OnOverflowClick,
                ReadingPlanUiEvent.OnOverflowDismiss,
                ReadingPlanUiEvent.OnOverflowOptionClick(OverflowOption.EDIT_START_DAY),
                ReadingPlanUiEvent.OnOverflowOptionClick(OverflowOption.DELETE_PROGRESS),
            ),
            uiEvents,
        )
    }
}
