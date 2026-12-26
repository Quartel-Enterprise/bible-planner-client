package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.feature.readingplan.presentation.model.OverflowOption
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent

internal class ReadingPlanEventMapper {
    fun map(event: ReadingPlanEvent): ReadingPlanUiEvent = when (event) {
        is ReadingPlanEvent.SelectPlan -> ReadingPlanUiEvent.OnPlanClick(event.plan)

        is ReadingPlanEvent.ToggleWeek -> ReadingPlanUiEvent.OnWeekExpandClick(event.weekNumber)

        is ReadingPlanEvent.ToggleDayRead -> ReadingPlanUiEvent.OnDayReadClick(
            dayNumber = event.dayNumber,
            weekNumber = event.weekNumber,
        )

        ReadingPlanEvent.ToggleUpcoming -> ReadingPlanUiEvent.OnToggleUpcomingExpanded

        ReadingPlanEvent.ToggleCompleted -> ReadingPlanUiEvent.OnToggleCompletedExpanded

        ReadingPlanEvent.SkipToToday -> ReadingPlanUiEvent.OnSkipToTodayClick

        is ReadingPlanEvent.OpenDay -> ReadingPlanUiEvent.OnDayClick(
            dayNumber = event.dayNumber,
            weekNumber = event.weekNumber,
        )

        is ReadingPlanEvent.ResumeReading -> ReadingPlanUiEvent.OnResumeReadingClick(
            weekNumber = event.weekNumber,
            dayNumber = event.dayNumber,
        )

        ReadingPlanEvent.OpenOptions -> ReadingPlanUiEvent.OnOverflowClick

        ReadingPlanEvent.DismissOptions -> ReadingPlanUiEvent.OnOverflowDismiss

        ReadingPlanEvent.EditStartDate -> ReadingPlanUiEvent.OnOverflowOptionClick(OverflowOption.EDIT_START_DAY)

        ReadingPlanEvent.DeleteProgress -> ReadingPlanUiEvent.OnOverflowOptionClick(OverflowOption.DELETE_PROGRESS)

        ReadingPlanEvent.ScrollToWeekCompleted -> ReadingPlanUiEvent.OnScrollToWeekCompleted

        ReadingPlanEvent.FlashCompleted -> ReadingPlanUiEvent.OnFlashCompleted
    }
}
