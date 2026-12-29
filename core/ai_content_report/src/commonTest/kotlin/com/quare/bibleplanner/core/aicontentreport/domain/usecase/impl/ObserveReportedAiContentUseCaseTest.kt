package com.quare.bibleplanner.core.aicontentreport.domain.usecase.impl

import com.quare.bibleplanner.core.aicontentreport.domain.model.ReportedAiContentModel
import com.quare.bibleplanner.core.aicontentreport.fake.FakeAiContentReportRepository
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveReportedAiContentUseCaseTest {
    private val chatAnswer = ReportedAiContentModel(
        source = AiContentSource.CHAT,
        content = "A chat answer",
    )
    private val dayStudy = ReportedAiContentModel(
        source = AiContentSource.DAY_STUDY,
        content = "A day study",
    )
    private lateinit var repository: FakeAiContentReportRepository
    private lateinit var emissions: List<Set<String>>

    @Test
    fun `GIVEN nothing reported WHEN observing a source THEN there are no texts`() = runTest {
        // Given
        prepareScenario(AiContentSource.CHAT)

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(emptySet()),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN texts of two sources WHEN observing one THEN only its texts are there`() = runTest {
        // Given
        prepareScenario(
            source = AiContentSource.DAY_STUDY,
            reported = setOf(chatAnswer, dayStudy),
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(setOf(dayStudy.content)),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN a source observed WHEN one of its texts is reported THEN the text joins the others`() = runTest {
        // Given
        prepareScenario(
            source = AiContentSource.CHAT,
            reported = setOf(chatAnswer),
        )
        runCurrent()

        // When
        repository.reported.value += chatAnswer.copy(content = "Another answer")
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                setOf(chatAnswer.content),
                setOf(chatAnswer.content, "Another answer"),
            ),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN a source observed WHEN a text of another source is reported THEN nothing new is emitted`() = runTest {
        // Given
        prepareScenario(
            source = AiContentSource.CHAT,
            reported = setOf(chatAnswer),
        )
        runCurrent()

        // When
        repository.reported.value += dayStudy
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(setOf(chatAnswer.content)),
            actual = emissions,
        )
    }

    private fun TestScope.prepareScenario(
        source: AiContentSource,
        reported: Set<ReportedAiContentModel> = emptySet(),
    ) {
        repository = FakeAiContentReportRepository().also { it.reported.value = reported }
        val useCase = ObserveReportedAiContentUseCase(repository)
        emissions = mutableListOf<Set<String>>().also { collected ->
            backgroundScope.launch { useCase(source).collect { collected += it } }
        }
    }
}
