package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyGenerationJob
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyGenerationStatus
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.testing.FakeChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.chapterstudy.testing.createChapterStudy
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationStatus
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.core.daystudy.domain.model.HistoricalContextModel
import com.quare.bibleplanner.core.daystudy.testing.FakeDayStudyGenerationCoordinator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.DayNavRoute
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsBackgroundWorkInProgressUseCaseTest {
    private val dayStudy = DayStudyModel(
        passageLabel = "Genesis 1",
        overview = "overview",
        chapterSummaries = emptyList(),
        takeaways = emptyList(),
        context = HistoricalContextModel(
            body = "body",
            facts = emptyList(),
        ),
        commonQuestions = emptyList(),
    )
    private var isListening = false
    private lateinit var useCase: IsBackgroundWorkInProgressUseCase

    @Test
    fun `GIVEN nothing under way WHEN asking THEN no work is in progress`() {
        // Given
        prepareScenario()

        // When
        val isInProgress = useCase()

        // Then
        assertFalse(isInProgress)
    }

    @Test
    fun `GIVEN a chapter being listened to WHEN asking THEN work is in progress`() {
        // Given
        prepareScenario(isListeningInProgress = true)

        // When
        val isInProgress = useCase()

        // Then
        assertTrue(isInProgress)
    }

    @Test
    fun `GIVEN a day study being generated WHEN asking THEN work is in progress`() {
        // Given
        prepareScenario(dayStudyStatuses = listOf(DayStudyGenerationStatus.Generating))

        // When
        val isInProgress = useCase()

        // Then
        assertTrue(isInProgress)
    }

    @Test
    fun `GIVEN a chapter study being generated beside a done one WHEN asking THEN work is in progress`() {
        // Given
        prepareScenario(
            chapterStudyStatuses = listOf(
                ChapterStudyGenerationStatus.Done(createChapterStudy()),
                ChapterStudyGenerationStatus.Generating,
            ),
        )

        // When
        val isInProgress = useCase()

        // Then
        assertTrue(isInProgress)
    }

    @Test
    fun `GIVEN only done and failed studies WHEN asking THEN no work is in progress`() {
        // Given
        prepareScenario(
            dayStudyStatuses = listOf(
                DayStudyGenerationStatus.Done(dayStudy),
                DayStudyGenerationStatus.Failed(
                    isLimitReached = false,
                    isOffline = true,
                ),
            ),
            chapterStudyStatuses = listOf(
                ChapterStudyGenerationStatus.Done(createChapterStudy()),
                ChapterStudyGenerationStatus.Failed(
                    isLimitReached = false,
                    isOffline = true,
                ),
            ),
        )

        // When
        val isInProgress = useCase()

        // Then
        assertFalse(isInProgress)
    }

    @Test
    fun `GIVEN listening that ended since the last answer WHEN asking again THEN no work is in progress`() {
        // Given
        prepareScenario(isListeningInProgress = true)
        useCase()
        isListening = false

        // When
        val isInProgress = useCase()

        // Then
        assertFalse(isInProgress)
    }

    private fun createDayStudyJob(
        dayNumber: Int,
        status: DayStudyGenerationStatus,
    ): DayStudyGenerationJob = DayStudyGenerationJob(
        key = "day-$dayNumber",
        label = "Day $dayNumber",
        dayRoute = DayNavRoute(
            dayNumber = dayNumber,
            weekNumber = 1,
            readingPlanType = "CHRONOLOGICAL",
        ),
        phase = null,
        status = status,
    )

    private fun createChapterStudyJob(
        chapterNumber: Int,
        status: ChapterStudyGenerationStatus,
    ): ChapterStudyGenerationJob = ChapterStudyGenerationJob(
        target = ChapterStudyTargetModel(
            bookId = BookId.GEN,
            chapterNumber = chapterNumber,
        ),
        phase = null,
        status = status,
    )

    private fun prepareScenario(
        isListeningInProgress: Boolean = false,
        dayStudyStatuses: List<DayStudyGenerationStatus> = emptyList(),
        chapterStudyStatuses: List<ChapterStudyGenerationStatus> = emptyList(),
    ) {
        isListening = isListeningInProgress
        useCase = IsBackgroundWorkInProgressUseCase(
            isListeningInProgress = { isListening },
            dayStudyGenerationCoordinator = FakeDayStudyGenerationCoordinator(pendingOpenKey = null).apply {
                jobsFlow.value = dayStudyStatuses.mapIndexed(::createDayStudyJob)
                // The fake keeps the count apart from the jobs, while the real coordinator derives it from them.
                generatingCount = dayStudyStatuses.count { it == DayStudyGenerationStatus.Generating }
            },
            chapterStudyGenerationCoordinator = FakeChapterStudyGenerationCoordinator().apply {
                jobsFlow.value = chapterStudyStatuses.mapIndexed(::createChapterStudyJob)
                generatingCount = chapterStudyStatuses.count { it == ChapterStudyGenerationStatus.Generating }
            },
        )
    }
}
