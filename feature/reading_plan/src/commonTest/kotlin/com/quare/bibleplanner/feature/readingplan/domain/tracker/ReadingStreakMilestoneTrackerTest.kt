package com.quare.bibleplanner.feature.readingplan.domain.tracker

import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.readingplan.domain.usecase.impl.day
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ReadingStreakMilestoneTrackerTest {
    private val planLength = 400
    private lateinit var tracker: ReadingStreakMilestoneTracker
    private lateinit var ownReadingMarks: FakeOwnReadingMarks
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        trackedEvents = mutableListOf()
        ownReadingMarks = FakeOwnReadingMarks(hasMarked = true)
        tracker = ReadingStreakMilestoneTracker(
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            ownReadingMarks = ownReadingMarks,
        )
    }

    @Test
    fun `GIVEN a first emission at a threshold WHEN observed THEN is not a milestone`() {
        // When
        val isMilestone = onDaysRead(1..7)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN a streak of 6 WHEN the person reads the seventh day THEN is the 7 day milestone`() {
        // Given
        onDaysRead(1..6)

        // When
        val isMilestone = onDaysRead(1..7)

        // Then
        assertMilestones(
            isMilestone = isMilestone,
            7,
        )
    }

    @Test
    fun `GIVEN a reached milestone WHEN the days are observed again THEN is not a milestone`() {
        // Given
        onDaysRead(1..6)
        onDaysRead(1..7)
        trackedEvents.clear()

        // When
        val isMilestone = onDaysRead(1..7)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN days read ahead WHEN the person reads the missing one THEN is the milestone the streak reaches`() {
        // Given
        onDaysRead(2..8)

        // When
        val isMilestone = onDaysRead(1..8)

        // Then
        assertMilestones(
            isMilestone = isMilestone,
            7,
        )
    }

    @Test
    fun `GIVEN a short streak WHEN another plan with a longer one is selected THEN is not a milestone`() {
        // Given
        onDaysRead(1..6)

        // When
        val isMilestone = onDaysRead(
            days = 1..7,
            plan = ReadingPlanType.BOOKS,
        )

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN a plan past a milestone WHEN leaving it and coming back THEN is not a milestone`() {
        // Given
        onDaysRead(1..40)
        onDaysRead(
            days = 1..1,
            plan = ReadingPlanType.BOOKS,
        )

        // When
        val isMilestone = onDaysRead(1..40)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN another plan was just selected WHEN the person reads its seventh day THEN is the milestone`() {
        // Given
        onDaysRead(1..40)
        onDaysRead(
            days = 1..6,
            plan = ReadingPlanType.BOOKS,
        )

        // When
        val isMilestone = onDaysRead(
            days = 1..7,
            plan = ReadingPlanType.BOOKS,
        )

        // Then
        assertMilestones(
            isMilestone = isMilestone,
            7,
        )
    }

    @Test
    fun `GIVEN an empty plan WHEN the sync brings the days read THEN is not a milestone`() {
        // Given
        ownReadingMarks.hasMarked = false
        onDaysRead(IntRange.EMPTY)

        // When
        val isMilestone = onDaysRead(1..40)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN a streak of 6 WHEN the sync brings the seventh day THEN is not a milestone`() {
        // Given
        ownReadingMarks.hasMarked = false
        onDaysRead(1..6)

        // When
        val isMilestone = onDaysRead(1..7)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN a streak below 30 WHEN the person marks many days at once THEN is not a milestone`() {
        // Given
        onDaysRead(1..10)

        // When
        val isMilestone = onDaysRead(1..31)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN a milestone that did not count WHEN the person reads the next day THEN is not a milestone`() {
        // Given
        onDaysRead(1..10)
        onDaysRead(1..31)

        // When
        val isMilestone = onDaysRead(1..32)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN a reached milestone WHEN its day is unmarked and marked again THEN is not a milestone`() {
        // Given
        onDaysRead(1..6)
        onDaysRead(1..7)
        trackedEvents.clear()
        onDaysRead(1..6)

        // When
        val isMilestone = onDaysRead(1..7)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN a long streak WHEN its first day is unmarked and marked again THEN is not a milestone`() {
        // Given
        onDaysRead(1..40)
        onDaysRead(2..40)

        // When
        val isMilestone = onDaysRead(1..40)

        // Then
        assertNoMilestone(isMilestone)
    }

    @Test
    fun `GIVEN the progress was deleted WHEN the person reaches 7 days again THEN is the 7 day milestone`() {
        // Given
        onDaysRead(1..6)
        onDaysRead(1..7)
        trackedEvents.clear()
        onDaysRead(IntRange.EMPTY)
        onDaysRead(1..6)

        // When
        val isMilestone = onDaysRead(1..7)

        // Then
        assertMilestones(
            isMilestone = isMilestone,
            7,
        )
    }

    @Test
    fun `GIVEN the progress was deleted in another plan WHEN reaching 7 days again THEN is the 7 day milestone`() {
        // Given
        onDaysRead(1..40)
        onDaysRead(
            days = 1..40,
            plan = ReadingPlanType.BOOKS,
        )
        onDaysRead(
            days = IntRange.EMPTY,
            plan = ReadingPlanType.BOOKS,
        )
        onDaysRead(1..6)

        // When
        val isMilestone = onDaysRead(1..7)

        // Then
        assertMilestones(
            isMilestone = isMilestone,
            7,
        )
    }

    private fun onDaysRead(
        days: IntRange,
        plan: ReadingPlanType = ReadingPlanType.CHRONOLOGICAL,
    ): Boolean = tracker.onDaysChange(
        plan = plan,
        days = (1..planLength).map { number ->
            planDay(
                number = number,
                isRead = number in days,
            )
        },
    )

    private fun planDay(
        number: Int,
        isRead: Boolean,
    ): DayModel = day(
        number = number,
        isRead = isRead,
    )

    private fun assertMilestones(
        isMilestone: Boolean,
        vararg streakDays: Int,
    ) {
        assertTrue(isMilestone)
        assertEquals(
            expected = streakDays.map { "reading_streak_milestone" to mapOf<String, Any>("streak_days" to it) },
            actual = trackedEvents,
        )
    }

    private fun assertNoMilestone(isMilestone: Boolean) {
        assertFalse(isMilestone)
        assertTrue(trackedEvents.isEmpty())
    }
}
