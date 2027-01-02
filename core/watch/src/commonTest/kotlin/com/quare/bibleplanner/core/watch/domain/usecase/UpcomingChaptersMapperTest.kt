package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.genesisVerses
import com.quare.bibleplanner.core.watch.fake.watchPlan
import com.quare.bibleplanner.core.watch.fake.wholeBookPassage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Two weeks of two days, a chapter of Genesis per day: 1 and 2 in week 1, 3 and 4 in week 2. */
internal class UpcomingChaptersMapperTest {
    private val weeks = listOf(
        week(
            number = 1,
            days = listOf(
                genesisDay(
                    number = 1,
                    chapterNumbers = 1..1,
                ),
                genesisDay(
                    number = 2,
                    chapterNumbers = 2..2,
                ),
            ),
        ),
        week(
            number = 2,
            days = listOf(
                genesisDay(
                    number = 1,
                    chapterNumbers = 3..3,
                ),
                genesisDay(
                    number = 2,
                    chapterNumbers = 4..4,
                ),
            ),
        ),
    )

    @Test
    fun `GIVEN a day to read WHEN mapping THEN has its chapters and the ones of the day after`() {
        // Given
        val nextDay = dayLocation(
            weekNumber = 1,
            dayNumber = 1,
        )

        // When
        val chapters = upcomingChapters(nextDay)

        // Then
        assertEquals(listOf(genesis(1), genesis(2)), chapters)
    }

    @Test
    fun `GIVEN the last day of a week WHEN mapping THEN the day after is the first of the next week`() {
        // Given
        val nextDay = dayLocation(
            weekNumber = 1,
            dayNumber = 2,
        )

        // When
        val chapters = upcomingChapters(nextDay)

        // Then
        assertEquals(listOf(genesis(2), genesis(3)), chapters)
    }

    @Test
    fun `GIVEN a day of the second week WHEN mapping THEN is not taken for the same day of the first`() {
        // Given
        val nextDay = dayLocation(
            weekNumber = 2,
            dayNumber = 1,
        )

        // When
        val chapters = upcomingChapters(nextDay)

        // Then
        assertEquals(listOf(genesis(3), genesis(4)), chapters)
    }

    @Test
    fun `GIVEN the last day of the plan WHEN mapping THEN has only its chapters`() {
        // Given
        val nextDay = dayLocation(
            weekNumber = 2,
            dayNumber = 2,
        )

        // When
        val chapters = upcomingChapters(nextDay)

        // Then
        assertEquals(listOf(genesis(4)), chapters)
    }

    @Test
    fun `GIVEN a finished plan WHEN mapping THEN has no chapters`() {
        // Given
        val nextDay = null

        // When
        val chapters = upcomingChapters(nextDay)

        // Then
        assertTrue(chapters.isEmpty())
    }

    @Test
    fun `GIVEN several chapters and a whole book WHEN mapping THEN has each chapter and the first of the book`() {
        // Given
        val plan = singleWeekPlan(
            planDay(
                number = 1,
                passages = listOf(
                    chaptersPassage(
                        bookId = BookId.GEN,
                        chapterNumbers = 1..3,
                    ),
                    wholeBookPassage(BookId.OBA),
                ),
            ),
        )

        // When
        val chapters = plan.toUpcomingChapters(VERSION_ID)

        // Then
        assertEquals(
            listOf(
                genesis(1),
                genesis(2),
                genesis(3),
                ChapterRef(
                    bibleVersionId = VERSION_ID,
                    bookId = BookId.OBA,
                    chapterNumber = 1,
                ),
            ),
            chapters,
        )
    }

    @Test
    fun `GIVEN a chapter split over the two days WHEN mapping THEN has it once`() {
        // Given
        val halves = listOf(
            genesisVerses(
                startVerse = 1,
                endVerse = 2,
            ),
            genesisVerses(
                startVerse = 3,
                endVerse = 4,
            ),
        )
        val days = halves.mapIndexed { index, passage ->
            planDay(
                number = index + 1,
                passages = listOf(passage),
            )
        }
        val plan = singleWeekPlan(*days.toTypedArray())

        // When
        val chapters = plan.toUpcomingChapters(VERSION_ID)

        // Then
        assertEquals(listOf(genesis(1)), chapters)
    }

    private fun upcomingChapters(nextDay: PlanDayLocationModel?): List<ChapterRef> = watchPlan(
        weeks = weeks,
        nextDay = nextDay,
    ).toUpcomingChapters(VERSION_ID)

    private fun singleWeekPlan(vararg days: DayModel): SelectedPlanModel = watchPlan(
        weeks = listOf(
            week(
                number = 1,
                days = days.toList(),
            ),
        ),
        nextDay = dayLocation(
            weekNumber = 1,
            dayNumber = 1,
        ),
    )

    private fun genesisDay(
        number: Int,
        chapterNumbers: IntRange,
    ): DayModel = planDay(
        number = number,
        passages = listOf(
            chaptersPassage(
                bookId = BookId.GEN,
                chapterNumbers = chapterNumbers,
            ),
        ),
    )

    private fun genesis(chapterNumber: Int): ChapterRef = ChapterRef(
        bibleVersionId = VERSION_ID,
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
    )

    private companion object {
        const val VERSION_ID = "ACF"
    }
}
