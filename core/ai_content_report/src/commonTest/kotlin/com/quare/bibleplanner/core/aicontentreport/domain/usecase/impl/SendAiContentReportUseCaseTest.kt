package com.quare.bibleplanner.core.aicontentreport.domain.usecase.impl

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult
import com.quare.bibleplanner.core.aicontentreport.fake.FakeAiContentReportRepository
import com.quare.bibleplanner.core.aicontentreport.fake.createReport
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SendAiContentReportUseCaseTest {
    private lateinit var repository: FakeAiContentReportRepository
    private lateinit var useCase: SendAiContentReportUseCase

    @Test
    fun `GIVEN a comment with spaces around it WHEN reporting THEN sends it trimmed and the rest untouched`() =
        runTest {
            // Given
            prepareScenario()
            val report = createReport(
                content = "  The answer\n",
                comment = "  Not what the \n verse says \n",
            )

            // When
            useCase(report)

            // Then
            assertEquals(
                expected = listOf(report.copy(comment = "Not what the \n verse says")),
                actual = repository.sentReports,
            )
        }

    @Test
    fun `GIVEN blank comments WHEN reporting THEN sends no comment`() = runTest {
        // Given
        prepareScenario()
        val blankComments = listOf("", "   ", "\n\t ")

        // When
        blankComments.forEach { comment -> useCase(createReport(comment = comment)) }

        // Then
        assertEquals(
            expected = List(blankComments.size) { createReport(comment = null) },
            actual = repository.sentReports,
        )
    }

    @Test
    fun `GIVEN no comment WHEN reporting THEN sends the report as it is`() = runTest {
        // Given
        prepareScenario()
        val report = createReport(comment = null)

        // When
        useCase(report)

        // Then
        assertEquals(
            expected = listOf(report),
            actual = repository.sentReports,
        )
    }

    @Test
    fun `GIVEN a refused report WHEN reporting THEN answers with the failure`() = runTest {
        // Given
        val refusal = AiContentReportResult.Failed(AiContentReportFailure.LimitReached(dailyLimit = 10))
        prepareScenario(result = refusal)

        // When
        val result = useCase(createReport())

        // Then
        assertEquals(
            expected = refusal,
            actual = result,
        )
    }

    private fun prepareScenario(result: AiContentReportResult = AiContentReportResult.Sent) {
        repository = FakeAiContentReportRepository(result)
        useCase = SendAiContentReportUseCase(repository)
    }
}
