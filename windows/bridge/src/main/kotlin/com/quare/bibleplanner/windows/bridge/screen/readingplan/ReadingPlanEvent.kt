package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: only the events the Windows screen sends, so the app can't reach one the screen doesn't handle.
@Serializable
internal sealed interface ReadingPlanEvent {
    @Serializable
    @SerialName("selectPlan")
    data class SelectPlan(
        val plan: ReadingPlanType,
    ) : ReadingPlanEvent

    @Serializable
    @SerialName("toggleWeek")
    data class ToggleWeek(
        val weekNumber: Int,
    ) : ReadingPlanEvent

    @Serializable
    @SerialName("toggleDayRead")
    data class ToggleDayRead(
        val weekNumber: Int,
        val dayNumber: Int,
    ) : ReadingPlanEvent

    @Serializable
    @SerialName("toggleUpcoming")
    data object ToggleUpcoming : ReadingPlanEvent

    @Serializable
    @SerialName("toggleCompleted")
    data object ToggleCompleted : ReadingPlanEvent

    @Serializable
    @SerialName("skipToToday")
    data object SkipToToday : ReadingPlanEvent

    @Serializable
    @SerialName("openDay")
    data class OpenDay(
        val weekNumber: Int,
        val dayNumber: Int,
    ) : ReadingPlanEvent

    // Why: opens the reader on the first chapter of the day still unread.
    @Serializable
    @SerialName("resumeReading")
    data class ResumeReading(
        val weekNumber: Int,
        val dayNumber: Int,
    ) : ReadingPlanEvent

    @Serializable
    @SerialName("openOptions")
    data object OpenOptions : ReadingPlanEvent

    @Serializable
    @SerialName("dismissOptions")
    data object DismissOptions : ReadingPlanEvent

    @Serializable
    @SerialName("editStartDate")
    data object EditStartDate : ReadingPlanEvent

    @Serializable
    @SerialName("deleteProgress")
    data object DeleteProgress : ReadingPlanEvent

    @Serializable
    @SerialName("scrollToWeekCompleted")
    data object ScrollToWeekCompleted : ReadingPlanEvent

    @Serializable
    @SerialName("flashCompleted")
    data object FlashCompleted : ReadingPlanEvent
}
