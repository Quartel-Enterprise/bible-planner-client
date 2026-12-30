package com.quare.bibleplanner.wear

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState

internal fun passage(
    chapterNumber: Int,
    isRead: Boolean = false,
    bookId: BookId = BookId.GEN,
): PassageModel = PassageModel(
    bookId = bookId,
    chapters = listOf(
        ChapterModel(
            number = chapterNumber,
            startVerse = null,
            endVerse = null,
            bookId = bookId,
        ),
    ),
    isRead = isRead,
    chapterRanges = chapterNumber.toString(),
)

internal fun planDay(): PlanDayLocationModel = PlanDayLocationModel(
    dayNumber = 3,
    weekNumber = 13,
    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
)

internal fun reading(mode: PlanMode): WatchTodayUiState.Reading = WatchTodayUiState.Reading(
    mode = mode,
    day = planDay(),
    dayIndex = 87,
    totalDays = 365,
    passages = listOf(passage(chapterNumber = 3)),
    streakDays = 12,
    queuedMarks = null,
)

internal fun playingChapter(isPlaying: Boolean = true): WatchNowPlayingModel = WatchNowPlayingModel.Listening(
    title = "Genesis 3",
    isPlaying = isPlaying,
    day = planDay(),
    rowIndex = null,
)

internal fun playingEpisode(title: String = "The fall"): WatchNowPlayingModel = WatchNowPlayingModel.Episode(
    title = title,
    isPlaying = true,
    bookId = BookId.GEN,
    episodeNumber = 2,
)
