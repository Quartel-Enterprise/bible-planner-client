package com.quare.bibleplanner.feature.readingplan.presentation.content

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.DaySituation
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Milestone
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.OverallProgress
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Streak
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PlanMotivationKeyTest {
    @Test
    fun `GIVEN every message WHEN getting its key THEN each has the one its text is found by`() {
        // Given
        val messages = listOf(
            OverallProgress.Zero,
            OverallProgress.EarlyStart,
            OverallProgress.BuildingSolid,
            OverallProgress.ApproachingThird,
            OverallProgress.PastThirty,
            OverallProgress.Halfway,
            OverallProgress.MoreThanHalf,
            OverallProgress.ThreeQuarters,
            OverallProgress.FinalStretch,
            OverallProgress.AlmostThere,
            OverallProgress.Completed,
            Streak.Day1,
            Streak.Day3,
            Streak.Day7,
            Streak.Day14,
            Streak.Day30,
            Streak.Day100,
            DaySituation.NotStarted,
            DaySituation.Started,
            DaySituation.Completed,
            DaySituation.OneOverdue,
            DaySituation.MultipleOverdue,
            Milestone.EnteredNewTestament,
            Milestone.FirstBookCompleted,
            Milestone.OnlyOneBookLeft(BookId.REV),
            Milestone.BookCompleted(BookId.GEN),
        )

        // When
        val keys = messages.map { message -> message.toMotivationKey() }

        // Then
        assertEquals(
            listOf(
                "overall_zero",
                "overall_early_start",
                "overall_building_solid",
                "overall_approaching_third",
                "overall_past_thirty",
                "overall_halfway",
                "overall_more_than_half",
                "overall_three_quarters",
                "overall_final_stretch",
                "overall_almost_there",
                "overall_completed",
                "streak_1",
                "streak_3",
                "streak_7",
                "streak_14",
                "streak_30",
                "streak_100",
                "day_not_started",
                "day_started",
                "day_completed",
                "day_one_overdue",
                "day_multiple_overdue",
                "milestone_entered_new_testament",
                "milestone_first_book_completed",
                "milestone_only_one_left",
                "milestone_book_completed",
            ),
            keys,
        )
    }

    @Test
    fun `GIVEN messages with and without a book WHEN getting the book THEN only the two milestones name one`() {
        // Given
        val messages = listOf(
            Milestone.OnlyOneBookLeft(BookId.REV),
            Milestone.BookCompleted(BookId.GEN),
            Milestone.FirstBookCompleted,
            Streak.Day7,
        )

        // When
        val books = messages.map { message -> message.getBookIdOrNull() }

        // Then
        assertEquals(
            listOf(
                BookId.REV,
                BookId.GEN,
                null,
                null,
            ),
            books,
        )
    }
}
