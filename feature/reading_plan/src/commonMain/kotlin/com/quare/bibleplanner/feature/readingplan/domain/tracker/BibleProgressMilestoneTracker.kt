package com.quare.bibleplanner.feature.readingplan.domain.tracker

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent

/*
 * Why: a threshold crossed by a sync was earned on another device or long ago, so it only raises the
 * highest one reached. One the person crossed by marking a lot at once is tracked, since they did get
 * that far, but is no moment to celebrate.
 */
internal class BibleProgressMilestoneTracker(
    private val trackEvent: TrackEvent,
    private val ownReadingMarks: OwnReadingMarks,
) {
    private val thresholds = listOf(25, 50, 75, 100)
    private var previousPercent: Float? = null
    private var highestReachedThreshold = 0

    fun onProgress(percent: Float): Boolean {
        val previous = previousPercent
        val highest = highestReachedThreshold
        val reached = thresholds.lastOrNull { percent >= it } ?: 0
        previousPercent = percent
        if (previous == null || percent == 0f) {
            highestReachedThreshold = reached
            return false
        }
        if (reached <= highest) return false
        highestReachedThreshold = reached
        if (!ownReadingMarks.hasJustMarked()) return false
        thresholds.filter { it in (highest + 1)..reached }.forEach(::trackMilestone)
        return percent - previous <= MAX_DAY_PERCENT
    }

    private fun trackMilestone(percent: Int) {
        trackEvent(
            name = AnalyticsEventNames.BIBLE_PROGRESS_MILESTONE,
            params = mapOf(AnalyticsParams.PERCENT to percent),
        )
    }

    private companion object {
        // Why: the longest day of the plans is 0.7% of the Bible, so a larger step is more than a day's reading.
        const val MAX_DAY_PERCENT = 1f
    }
}
