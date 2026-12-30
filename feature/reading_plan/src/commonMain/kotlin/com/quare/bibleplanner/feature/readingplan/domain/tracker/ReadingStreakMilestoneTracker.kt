package com.quare.bibleplanner.feature.readingplan.domain.tracker

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.readingStreak
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent

/*
 * Why: the streak also grows when another plan is selected, when a sync brings days, and when many
 * days are marked at once. None of them is a habit the person just reached, so they only raise the
 * highest threshold of the plan, and the milestone is the one crossed by reading a single day here.
 */
internal class ReadingStreakMilestoneTracker(
    private val trackEvent: TrackEvent,
    private val ownReadingMarks: OwnReadingMarks,
) {
    private val thresholds = listOf(7, 30, 100, 365)
    private val highestReachedThresholds = mutableMapOf<ReadingPlanType, Int>()
    private var previousPlan: ReadingPlanType? = null
    private var previousReadDays = 0

    fun onDaysChange(
        plan: ReadingPlanType,
        days: List<DayModel>,
    ): Boolean {
        val readDays = days.count { it.isRead }
        val isSamePlan = plan == previousPlan
        val hasReadOneDay = isSamePlan && readDays - previousReadDays == 1
        previousPlan = plan
        previousReadDays = readDays

        /*
         * Why: a plan left with no day read, as deleting the progress leaves both, starts over; unmarking a day and
         * marking it again earns nothing new.
         */
        if (isSamePlan && readDays == 0) highestReachedThresholds.clear()

        val streakDays = days.readingStreak
        val reached = thresholds.lastOrNull { streakDays >= it } ?: 0
        val highest = highestReachedThresholds[plan] ?: 0
        highestReachedThresholds[plan] = maxOf(highest, reached)
        if (reached <= highest || !hasReadOneDay || !ownReadingMarks.hasJustMarked()) return false

        thresholds.filter { it in (highest + 1)..reached }.forEach(::trackMilestone)
        return true
    }

    private fun trackMilestone(streakDays: Int) {
        trackEvent(
            name = AnalyticsEventNames.READING_STREAK_MILESTONE,
            params = mapOf(AnalyticsParams.STREAK_DAYS to streakDays),
        )
    }
}
