package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationStatus
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyPhaseModel
import com.quare.bibleplanner.core.daystudy.domain.model.HistoricalContextModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyBackgroundGenerationUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyBackgroundGenerationUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class BackgroundStudiesMapperTest {
    private val mapper = BackgroundStudiesMapper()
    private val generatingJob = job(
        key = "a",
        label = "Genesis 1-3",
        phase = DayStudyPhaseModel.CONTEXT,
    )
    private val readyJob = job(
        key = "b",
        label = "Genesis 4-6",
        status = DayStudyGenerationStatus.Done(
            DayStudyModel(
                passageLabel = "Genesis 4-6",
                overview = "An overview",
                chapterSummaries = emptyList(),
                takeaways = emptyList(),
                context = HistoricalContextModel(
                    body = "A context",
                    facts = emptyList(),
                ),
                commonQuestions = emptyList(),
            ),
        ),
    )

    @Test
    fun `GIVEN a study being generated and a ready one WHEN mapping the state THEN has both in order`() {
        // Given
        val state = state()

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            BackgroundStudiesState(
                studies = listOf(
                    BackgroundStudyState(
                        key = "a",
                        reading = "Genesis 1-3",
                        phase = 2,
                        isReady = false,
                    ),
                    BackgroundStudyState(
                        key = "b",
                        reading = "Genesis 4-6",
                        phase = 0,
                        isReady = true,
                    ),
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN no phase yet and each one WHEN mapping the state THEN counts them from the reading`() {
        // Given
        val phases = listOf(null) + DayStudyPhaseModel.entries
        val state = state(
            jobs = phases.map { phase ->
                job(
                    key = "study-$phase",
                    phase = phase,
                )
            },
        )

        // When
        val indexes = mapper.mapState(state).studies.map(BackgroundStudyState::phase)

        // Then
        assertEquals(listOf(0, 0, 1, 2, 3), indexes)
    }

    @Test
    fun `GIVEN a hidden state that keeps its last jobs WHEN mapping it THEN there are no studies`() {
        // Given
        val state = state(isVisible = false)

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(BackgroundStudiesState(studies = emptyList()), mapped)
    }

    @Test
    fun `GIVEN several studies WHEN opening one THEN sends the job with its key`() {
        // Given
        val event = BackgroundStudiesEvent.Open(key = "b")

        // When
        val mapped = mapper.mapEventOrNull(
            event = event,
            state = state(),
        )

        // Then
        assertEquals(DayStudyBackgroundGenerationUiEvent.OnOpenClick(readyJob), mapped)
    }

    @Test
    fun `GIVEN a study that left while others stay WHEN opening it THEN there is no event`() {
        // Given
        val state = state(jobs = listOf(readyJob))

        // When
        val mapped = mapper.mapEventOrNull(
            event = BackgroundStudiesEvent.Open(key = "a"),
            state = state,
        )

        // Then
        assertNull(mapped)
    }

    @Test
    fun `GIVEN the last study left and the hidden state keeps it WHEN opening it THEN there is no event`() {
        // Given
        val state = state(
            isVisible = false,
            jobs = listOf(readyJob),
        )

        // When
        val mapped = mapper.mapEventOrNull(
            event = BackgroundStudiesEvent.Open(key = "b"),
            state = state,
        )

        // Then
        assertNull(mapped)
    }

    @Test
    fun `GIVEN several studies WHEN dismissing one THEN dismisses its key alone`() {
        // Given
        val event = BackgroundStudiesEvent.Dismiss(key = "a")

        // When
        val mapped = mapper.mapEventOrNull(
            event = event,
            state = state(),
        )

        // Then
        assertEquals(DayStudyBackgroundGenerationUiEvent.OnDismissClick(listOf("a")), mapped)
    }

    private fun job(
        key: String,
        label: String = "Genesis 1-3",
        phase: DayStudyPhaseModel? = null,
        status: DayStudyGenerationStatus = DayStudyGenerationStatus.Generating,
    ): DayStudyGenerationJob = DayStudyGenerationJob(
        key = key,
        label = label,
        dayRoute = DayNavRoute(
            dayNumber = 2,
            weekNumber = 1,
            readingPlanType = "BOOKS",
        ),
        phase = phase,
        status = status,
    )

    private fun state(
        isVisible: Boolean = true,
        jobs: List<DayStudyGenerationJob> = listOf(generatingJob, readyJob),
    ): DayStudyBackgroundGenerationUiState = DayStudyBackgroundGenerationUiState(
        isVisible = isVisible,
        jobs = jobs,
    )
}
