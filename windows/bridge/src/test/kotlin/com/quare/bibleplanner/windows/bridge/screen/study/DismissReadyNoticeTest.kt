package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationStatus
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.core.daystudy.domain.model.HistoricalContextModel
import com.quare.bibleplanner.core.daystudy.testing.FakeDayStudyGenerationCoordinator
import com.quare.bibleplanner.core.model.route.DayNavRoute
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DismissReadyNoticeTest {
    private val dayRoute = DayNavRoute(
        dayNumber = 1,
        weekNumber = 2,
        readingPlanType = "CHRONOLOGICAL",
    )
    private val otherDayRoutes = listOf(
        dayRoute.copy(dayNumber = 3),
        dayRoute.copy(weekNumber = 3),
        dayRoute.copy(readingPlanType = "BOOKS"),
    )
    private val done = DayStudyGenerationStatus.Done(
        DayStudyModel(
            passageLabel = "Genesis 1",
            overview = "overview",
            chapterSummaries = emptyList(),
            takeaways = emptyList(),
            context = HistoricalContextModel(
                body = "body",
                facts = emptyList(),
            ),
            commonQuestions = emptyList(),
        ),
    )
    private lateinit var coordinator: FakeDayStudyGenerationCoordinator

    @Test
    fun `GIVEN the study of the day is ready WHEN it is seen THEN its notice is dismissed`() {
        // Given
        prepareScenario(dayRoute to done)

        // When
        coordinator.dismissReadyNotice(dayRoute)

        // Then
        assertEquals(listOf(coordinator.keyOf(dayRoute)), coordinator.dismissedFromCardKeys)
    }

    @Test
    fun `GIVEN the study of the day is ready WHEN it is seen THEN its job is only hidden from the notice`() {
        // Given
        prepareScenario(dayRoute to done)
        val jobs = coordinator.jobs.value

        // When
        coordinator.dismissReadyNotice(dayRoute)

        // Then
        assertEquals(jobs, coordinator.jobs.value)
        assertEquals(emptyList(), coordinator.acknowledgedKeys)
    }

    @Test
    fun `GIVEN a study still being generated WHEN its day is seen THEN its notice stays`() {
        // Given
        prepareScenario(dayRoute to DayStudyGenerationStatus.Generating)

        // When
        coordinator.dismissReadyNotice(dayRoute)

        // Then
        assertEquals(emptyList(), coordinator.dismissedFromCardKeys)
    }

    @Test
    fun `GIVEN a study that failed WHEN its day is seen THEN its notice stays`() {
        // Given
        prepareScenario(
            dayRoute to DayStudyGenerationStatus.Failed(
                isLimitReached = false,
                isOffline = false,
            ),
        )

        // When
        coordinator.dismissReadyNotice(dayRoute)

        // Then
        assertEquals(emptyList(), coordinator.dismissedFromCardKeys)
    }

    @Test
    fun `GIVEN no job WHEN a day is seen THEN nothing is dismissed`() {
        // Given
        prepareScenario()

        // When
        coordinator.dismissReadyNotice(dayRoute)

        // Then
        assertEquals(emptyList(), coordinator.dismissedFromCardKeys)
    }

    @Test
    fun `GIVEN ready studies of several days WHEN one day is seen THEN the notices of the others stay`() {
        // Given
        val jobs = (otherDayRoutes + dayRoute).map { route -> route to done }
        prepareScenario(*jobs.toTypedArray())

        // When
        coordinator.dismissReadyNotice(dayRoute)

        // Then
        assertEquals(listOf(coordinator.keyOf(dayRoute)), coordinator.dismissedFromCardKeys)
    }

    @Test
    fun `GIVEN a day being generated and others ready WHEN that day is seen THEN every notice stays`() {
        // Given
        val otherJobs = otherDayRoutes.map { route -> route to done }
        prepareScenario(
            dayRoute to DayStudyGenerationStatus.Generating,
            *otherJobs.toTypedArray(),
        )

        // When
        coordinator.dismissReadyNotice(dayRoute)

        // Then
        assertEquals(emptyList(), coordinator.dismissedFromCardKeys)
    }

    private fun prepareScenario(vararg statuses: Pair<DayNavRoute, DayStudyGenerationStatus>) {
        coordinator = FakeDayStudyGenerationCoordinator(pendingOpenKey = null).apply {
            jobsFlow.value = statuses.map { (route, status) ->
                DayStudyGenerationJob(
                    key = keyOf(route),
                    label = "Genesis 1",
                    dayRoute = route,
                    phase = null,
                    status = status,
                )
            }
        }
    }
}
