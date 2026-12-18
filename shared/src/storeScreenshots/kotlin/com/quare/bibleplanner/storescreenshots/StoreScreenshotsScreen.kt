package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.ChatEntrySource
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.model.route.NavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute

private fun createSampleReaderRoute(): ReadNavRoute = ReadNavRoute(
    bookId = BookId.GEN.name,
    chapterNumber = 1,
    isChapterRead = false,
    isFromBookDetails = false,
    targetVerseNumbers = emptyList(),
)

/*
 * Why: the screens of scripts/store-screenshots/screens.tsv, by the code the captures launch them with: a main tab, the
 * plan's being the one the app opens on, or a route pushed over it. Every reading is Genesis 1-3 (week 1, day 1 of the
 * books plan), the passage a shopper recognises from a thumbnail.
 */
internal enum class StoreScreenshotsScreen(
    val code: String,
    val route: NavRoute?,
    val tab: MainNavRouteDestination?,
) {
    PLAN(
        code = "plan",
        route = null,
        tab = null,
    ),
    BOOKS(
        code = "books",
        route = null,
        tab = MainNavRouteDestination.Books,
    ),
    EPISODES(
        code = "episodes",
        route = null,
        tab = MainNavRouteDestination.Episodes,
    ),

    // Why: a book's introduction, the episode everyone can play.
    EPISODE_PLAYER(
        code = "episode_player",
        route = EpisodePlayerNavRoute(
            bookId = BookId.GEN.name,
            episodeNumber = 0,
        ),
        tab = MainNavRouteDestination.Episodes,
    ),

    DAY(
        code = "day",
        route = DayNavRoute(
            dayNumber = SAMPLE_DAY,
            weekNumber = SAMPLE_WEEK,
            readingPlanType = ReadingPlanType.BOOKS.name,
        ),
        tab = null,
    ),

    // Why: the chapter the seed serves the sample verses of (StoreScreenshotsBible).
    READ(
        code = "read",
        route = createSampleReaderRoute(),
        tab = null,
    ),

    // Why: the same chapter while the narration reads it, which the Apple seed starts.
    LISTENING(
        code = "listening",
        route = createSampleReaderRoute(),
        tab = null,
    ),

    // Why: the same chapter with the sample reader's highlights and note.
    ANNOTATIONS(
        code = "annotations",
        route = createSampleReaderRoute(),
        tab = null,
    ),

    // Why: the study the seed caches opens by itself; the UI test taps its context and questions tabs.
    STUDY(
        code = "study",
        route = DayStudyNavRoute(
            dayNumber = SAMPLE_DAY,
            weekNumber = SAMPLE_WEEK,
            readingPlanType = ReadingPlanType.BOOKS.name,
        ),
        tab = null,
    ),

    // Why: the day's own thread, which the chat opens by itself, as from the study's questions.
    CHAT(
        code = "chat",
        route = ChatNavRoute(
            source = ChatEntrySource.DAY_STUDY_QUESTIONS,
            dayNumber = SAMPLE_DAY,
            weekNumber = SAMPLE_WEEK,
            readingPlanType = ReadingPlanType.BOOKS.name,
            bookId = null,
            chapterNumber = null,
        ),
        tab = null,
    ),
    ;

    companion object {
        fun fromCode(code: String?): StoreScreenshotsScreen =
            entries.firstOrNull { screen -> screen.code == code } ?: error("Unknown store screenshot screen: $code")
    }
}
