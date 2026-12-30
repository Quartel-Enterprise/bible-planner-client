package com.quare.bibleplanner.wear.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface WearRoute : NavKey {
    @Serializable
    data object Home : WearRoute

    @Serializable
    data class Day(
        val weekNumber: Int,
        val dayNumber: Int,
        val readingPlanType: ReadingPlanType,
    ) : WearRoute

    // Why: with no rowIndex it opens the first chapter of the day still to be read.
    @Serializable
    data class Reader(
        val weekNumber: Int,
        val dayNumber: Int,
        val readingPlanType: ReadingPlanType,
        val rowIndex: Int?,
    ) : WearRoute

    // Why: with no rowIndex it plays the day's whole reading.
    @Serializable
    data class Listening(
        val weekNumber: Int,
        val dayNumber: Int,
        val readingPlanType: ReadingPlanType,
        val rowIndex: Int?,
    ) : WearRoute

    @Serializable
    data object EpisodeList : WearRoute

    // Why: going back to a paused episode leaves it paused, while tapping it to listen plays it.
    @Serializable
    data class EpisodePlayer(
        val bookId: BookId,
        val episodeNumber: Int,
        val shouldResume: Boolean,
    ) : WearRoute

    // Why: a chapter outside the plan, as the passage an episode talks about.
    @Serializable
    data class Chapter(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : WearRoute

    @Serializable
    data object BibleVersion : WearRoute

    @Serializable
    data class DayComplete(
        val weekNumber: Int,
        val dayNumber: Int,
        val readingPlanType: ReadingPlanType,
    ) : WearRoute
}

internal fun PlanDayLocationModel.toDayRoute(): WearRoute.Day = WearRoute.Day(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)

internal fun PlanDayLocationModel.toDayCompleteRoute(): WearRoute.DayComplete = WearRoute.DayComplete(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)

internal fun WearRoute.Day.toLocation(): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)

internal fun WearRoute.DayComplete.toLocation(): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)

internal fun PlanDayLocationModel.toReaderRoute(rowIndex: Int?): WearRoute.Reader = WearRoute.Reader(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
    rowIndex = rowIndex,
)

internal fun WearRoute.Reader.toLocation(): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)

internal fun PlanDayLocationModel.toListeningRoute(rowIndex: Int?): WearRoute.Listening = WearRoute.Listening(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
    rowIndex = rowIndex,
)

internal fun WearRoute.Listening.toLocation(): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)
