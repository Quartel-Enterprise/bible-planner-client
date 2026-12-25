package com.quare.bibleplanner.feature.readingplan.presentation.content

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.DaySituation
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Milestone
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.OverallProgress
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Streak

// Why: a UI that isn't Kotlin (React, the Windows app) gets the message by this key and finds its own text for it.
fun PlanMotivationMessage.toMotivationKey(): String = when (this) {
    OverallProgress.Zero -> "overall_zero"
    OverallProgress.EarlyStart -> "overall_early_start"
    OverallProgress.BuildingSolid -> "overall_building_solid"
    OverallProgress.ApproachingThird -> "overall_approaching_third"
    OverallProgress.PastThirty -> "overall_past_thirty"
    OverallProgress.Halfway -> "overall_halfway"
    OverallProgress.MoreThanHalf -> "overall_more_than_half"
    OverallProgress.ThreeQuarters -> "overall_three_quarters"
    OverallProgress.FinalStretch -> "overall_final_stretch"
    OverallProgress.AlmostThere -> "overall_almost_there"
    OverallProgress.Completed -> "overall_completed"
    Streak.Day1 -> "streak_1"
    Streak.Day3 -> "streak_3"
    Streak.Day7 -> "streak_7"
    Streak.Day14 -> "streak_14"
    Streak.Day30 -> "streak_30"
    Streak.Day100 -> "streak_100"
    DaySituation.NotStarted -> "day_not_started"
    DaySituation.Started -> "day_started"
    DaySituation.Completed -> "day_completed"
    DaySituation.OneOverdue -> "day_one_overdue"
    DaySituation.MultipleOverdue -> "day_multiple_overdue"
    Milestone.EnteredNewTestament -> "milestone_entered_new_testament"
    Milestone.FirstBookCompleted -> "milestone_first_book_completed"
    is Milestone.OnlyOneBookLeft -> "milestone_only_one_left"
    is Milestone.BookCompleted -> "milestone_book_completed"
}

// Why: only two milestones name a book.
fun PlanMotivationMessage.getBookIdOrNull(): BookId? = when (this) {
    is Milestone.OnlyOneBookLeft -> bookId
    is Milestone.BookCompleted -> bookId
    else -> null
}
