package com.quare.bibleplanner.core.todayreading.domain.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import com.quare.bibleplanner.core.todayreading.fake.chaptersPassage
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TodayReadingMapperTest {
    private val passages = listOf(
        chaptersPassage(
            bookId = BookId.EXO,
            chapterNumbers = 1..2,
        ),
    )
    private val nextDay = PlanDayRef(
        weekNumber = 2,
        dayNumber = 3,
        globalIndex = 10,
        passages = passages,
        plannedReadDate = null,
    )
    private val nextDayLocation = PlanDayLocationModel(
        weekNumber = 2,
        dayNumber = 3,
        readingPlanType = ReadingPlanType.BOOKS,
    )

    @Test
    fun `GIVEN a next day that is the first or today or late WHEN mapping THEN it is due`() {
        // Given
        val modes = listOf(PlanMode.New, PlanMode.OnTrack, PlanMode.Behind)

        // When
        val readings = modes.map { mode -> plan(mode).toTodayReading() }

        // Then
        assertEquals(
            modes.map { mode ->
                TodayReadingModel.Due(
                    mode = mode,
                    day = nextDayLocation,
                    dayIndex = 10,
                    totalDays = TOTAL_DAYS,
                    passages = passages,
                    streakDays = SHOWN_STREAK_DAYS,
                )
            },
            readings,
        )
    }

    @Test
    fun `GIVEN the reading of today done or days ahead WHEN mapping THEN it is up to date with the next day`() {
        // Given
        val modes = listOf(PlanMode.CaughtUp, PlanMode.Ahead)

        // When
        val readings = modes.map { mode -> plan(mode).toTodayReading() }

        // Then
        assertEquals(
            modes.map { mode ->
                TodayReadingModel.UpToDate(
                    mode = mode,
                    nextDay = nextDayLocation,
                    nextDayIndex = 10,
                    totalDays = TOTAL_DAYS,
                    nextPassages = passages,
                    streakDays = SHOWN_STREAK_DAYS,
                )
            },
            readings,
        )
    }

    @Test
    fun `GIVEN no day left WHEN mapping THEN the plan is done with its total of days`() {
        // Given
        val plan = plan(
            mode = PlanMode.Done,
            nextDay = null,
        )

        // When
        val reading = plan.toTodayReading()

        // Then
        assertEquals(TodayReadingModel.PlanDone(totalDays = TOTAL_DAYS), reading)
    }

    private fun plan(
        mode: PlanMode,
        nextDay: PlanDayRef? = this.nextDay,
    ): SelectedPlanModel = SelectedPlanModel(
        readingPlanType = ReadingPlanType.BOOKS,
        weeks = emptyList(),
        status = PlanStatus(
            mode = mode,
            nextDay = nextDay,
            todayDay = null,
            totalDays = TOTAL_DAYS,
            readDays = 9,
            // Differs from the shown streak on purpose, so showing the wrong one fails.
            streakDays = SHOWN_STREAK_DAYS + 1,
            shownStreakDays = SHOWN_STREAK_DAYS,
            daysAhead = 0,
            daysBehind = 0,
            daysSinceLastRead = null,
        ),
    )

    private companion object {
        const val SHOWN_STREAK_DAYS = 5
        const val TOTAL_DAYS = 14
    }
}
