package com.quare.bibleplanner.feature.readingplan.domain.tracker

import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class BibleProgressMilestoneTrackerTest {
    private lateinit var tracker: BibleProgressMilestoneTracker
    private lateinit var ownReadingMarks: FakeOwnReadingMarks
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        trackedEvents = mutableListOf()
        ownReadingMarks = FakeOwnReadingMarks(hasMarked = true)
        tracker = BibleProgressMilestoneTracker(
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            ownReadingMarks = ownReadingMarks,
        )
    }

    @Test
    fun `GIVEN a first emission above a threshold WHEN observed THEN is not a milestone`() {
        // When
        val isMilestone = tracker.onProgress(60f)

        // Then
        assertFalse(isMilestone)
        assertTrackedPercents()
    }

    @Test
    fun `GIVEN a progress just below 25 WHEN a chapter crosses it THEN is the 25 milestone`() {
        // Given
        tracker.onProgress(24.9f)

        // When
        val isMilestone = tracker.onProgress(25.1f)

        // Then
        assertTrue(isMilestone)
        assertTrackedPercents(25)
    }

    @Test
    fun `GIVEN a progress below 25 WHEN a whole book crosses it THEN only tracks the milestone`() {
        // Given
        tracker.onProgress(20f)

        // When
        val isMilestone = tracker.onProgress(27.9f)

        // Then
        assertFalse(isMilestone)
        assertTrackedPercents(25)
    }

    @Test
    fun `GIVEN a progress below 25 WHEN a bulk action crosses several thresholds THEN tracks one event for each`() {
        // Given
        tracker.onProgress(10f)

        // When
        val isMilestone = tracker.onProgress(80f)

        // Then
        assertFalse(isMilestone)
        assertTrackedPercents(25, 50, 75)
    }

    @Test
    fun `GIVEN no progress WHEN the sync brings the one of the account THEN is not a milestone`() {
        // Given
        ownReadingMarks.hasMarked = false
        tracker.onProgress(0f)

        // When
        val isMilestone = tracker.onProgress(60f)

        // Then
        assertFalse(isMilestone)
        assertTrackedPercents()
    }

    @Test
    fun `GIVEN a progress just below 25 WHEN the sync brings a chapter THEN is not a milestone`() {
        // Given
        ownReadingMarks.hasMarked = false
        tracker.onProgress(24.9f)

        // When
        val isMilestone = tracker.onProgress(25.1f)

        // Then
        assertFalse(isMilestone)
        assertTrackedPercents()
    }

    @Test
    fun `GIVEN a threshold the sync crossed WHEN the person reads a chapter THEN is not a milestone`() {
        // Given
        ownReadingMarks.hasMarked = false
        tracker.onProgress(0f)
        tracker.onProgress(60f)
        ownReadingMarks.hasMarked = true

        // When
        val isMilestone = tracker.onProgress(60.1f)

        // Then
        assertFalse(isMilestone)
        assertTrackedPercents()
    }

    @Test
    fun `GIVEN a crossed threshold WHEN progress drops and re-crosses it THEN is not a milestone`() {
        // Given
        tracker.onProgress(24.9f)
        tracker.onProgress(25.1f)
        trackedEvents.clear()
        tracker.onProgress(24.9f)

        // When
        val isMilestone = tracker.onProgress(25.1f)

        // Then
        assertFalse(isMilestone)
        assertTrackedPercents()
    }

    @Test
    fun `GIVEN the progress was deleted WHEN a threshold is crossed again THEN is a milestone again`() {
        // Given
        tracker.onProgress(24.9f)
        tracker.onProgress(25.1f)
        trackedEvents.clear()
        tracker.onProgress(0f)
        tracker.onProgress(24.9f)

        // When
        val isMilestone = tracker.onProgress(25.1f)

        // Then
        assertTrue(isMilestone)
        assertTrackedPercents(25)
    }

    @Test
    fun `GIVEN progress just below completion WHEN it reaches 100 THEN is the 100 milestone`() {
        // Given
        tracker.onProgress(99.9f)

        // When
        val isMilestone = tracker.onProgress(100f)

        // Then
        assertTrue(isMilestone)
        assertTrackedPercents(100)
    }

    private fun assertTrackedPercents(vararg percents: Int) {
        assertEquals(
            expected = percents.map { "bible_progress_milestone" to mapOf<String, Any>("percent" to it) },
            actual = trackedEvents,
        )
    }
}
