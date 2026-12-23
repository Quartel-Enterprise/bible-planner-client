package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.fake.chaptersPassage
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.planDay
import com.quare.bibleplanner.core.watch.fake.watchPlan
import com.quare.bibleplanner.core.watch.fake.week
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Three days: Genesis 1 and 2, Genesis 3 and 4, Genesis 5 and 6. */
internal class DownloadUpcomingChaptersUseCaseTest {
    private val firstDay = dayLocation(
        weekNumber = 1,
        dayNumber = 1,
    )

    private lateinit var requestedChapters: MutableList<ChapterRef>
    private lateinit var downloadUpcomingChapters: DownloadUpcomingChaptersUseCase

    @Test
    fun `GIVEN a day to read WHEN downloading THEN asks for its chapters and the next day ones in the version`() =
        runTest {
            // Given
            prepareScenario()

            // When
            downloadUpcomingChapters()

            // Then
            assertEquals((1..4).map(::genesis), requestedChapters)
        }

    @Test
    fun `GIVEN a chapter that fails WHEN downloading THEN leaves the others for the next time`() = runTest {
        // Given
        prepareScenario(failingChapterNumber = 2)

        // When
        downloadUpcomingChapters()

        // Then
        assertEquals((1..2).map(::genesis), requestedChapters)
    }

    @Test
    fun `GIVEN a finished plan WHEN downloading THEN asks for nothing`() = runTest {
        // Given
        prepareScenario(nextDay = null)

        // When
        downloadUpcomingChapters()

        // Then
        assertTrue(requestedChapters.isEmpty())
    }

    private fun genesis(chapterNumber: Int): ChapterRef = ChapterRef(
        bibleVersionId = VERSION_ID,
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
    )

    private fun prepareScenario(
        nextDay: PlanDayLocationModel? = firstDay,
        failingChapterNumber: Int? = null,
    ) {
        val plan = watchPlan(
            weeks = listOf(
                week(
                    number = 1,
                    days = listOf(1..2, 3..4, 5..6).mapIndexed { index, chapterNumbers ->
                        planDay(
                            number = index + 1,
                            passages = listOf(
                                chaptersPassage(
                                    bookId = BookId.GEN,
                                    chapterNumbers = chapterNumbers,
                                ),
                            ),
                        )
                    },
                ),
            ),
            nextDay = nextDay,
        )
        requestedChapters = mutableListOf()
        downloadUpcomingChapters = DownloadUpcomingChaptersUseCase(
            observeWatchPlan = { MutableStateFlow(plan) },
            getSelectedVersionId = { MutableStateFlow(VERSION_ID) },
            downloadChapter = { chapter ->
                requestedChapters += chapter
                if (chapter.chapterNumber == failingChapterNumber) {
                    Result.failure(IllegalStateException("server error"))
                } else {
                    Result.success(Unit)
                }
            },
        )
    }

    private companion object {
        const val VERSION_ID = "ACF"
    }
}
