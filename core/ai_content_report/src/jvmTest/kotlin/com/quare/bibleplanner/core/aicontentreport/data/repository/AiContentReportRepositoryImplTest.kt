package com.quare.bibleplanner.core.aicontentreport.data.repository

import com.quare.bibleplanner.core.aicontentreport.data.datasource.AiContentReportRemoteDataSource
import com.quare.bibleplanner.core.aicontentreport.data.dto.AiContentReportRequestDto
import com.quare.bibleplanner.core.aicontentreport.data.mapper.AiContentReportFailureMapper
import com.quare.bibleplanner.core.aicontentreport.data.mapper.AiContentReportRequestMapper
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult
import com.quare.bibleplanner.core.aicontentreport.domain.model.ReportedAiContentModel
import com.quare.bibleplanner.core.aicontentreport.fake.createReport
import com.quare.bibleplanner.core.aicontentreport.fake.createRestException
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.utils.locale.Language
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
internal class AiContentReportRepositoryImplTest {
    private val report = createReport()
    private val reportedContent = ReportedAiContentModel(
        source = report.source,
        content = report.content,
    )
    private lateinit var userId: MutableStateFlow<String?>
    private var isRefreshFailing = false
    private lateinit var remoteDataSource: FakeAiContentReportRemoteDataSource
    private lateinit var repository: AiContentReportRepositoryImpl

    @Test
    fun `GIVEN a signed-in account WHEN sending THEN sends the report in the app language`() = runTest {
        // Given
        prepareScenario(language = Language.SPANISH)

        // When
        val result = repository.send(report)

        // Then
        assertEquals(
            expected = AiContentReportResult.Sent,
            actual = result,
        )
        assertEquals(
            expected = listOf(
                AiContentReportRequestDto(
                    source = "ai_chat",
                    reference = report.reference,
                    reason = "wrong",
                    comment = null,
                    content = report.content,
                    language = "es",
                ),
            ),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN no signed-in account WHEN sending THEN the session ended and nothing is sent`() = runTest {
        // Given
        prepareScenario(signedInUserId = null)

        // When
        val result = repository.send(report)

        // Then
        assertEquals(
            expected = AiContentReportResult.Failed(AiContentReportFailure.SessionEnded),
            actual = result,
        )
        assertEquals(
            expected = emptyList(),
            actual = remoteDataSource.requests,
        )
    }

    @Test
    fun `GIVEN the daily limit reached WHEN sending THEN fails with the limit`() = runTest {
        // Given
        prepareScenario(
            failure = createRestException(
                status = HttpStatusCode.TooManyRequests,
                body = """{"code":"REPORT_LIMIT_REACHED","daily_limit":10}""",
            ),
        )

        // When
        val result = repository.send(report)

        // Then
        assertEquals(
            expected = AiContentReportResult.Failed(AiContentReportFailure.LimitReached(dailyLimit = 10)),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an unexpected error WHEN sending THEN it is unavailable`() = runTest {
        // Given
        prepareScenario(failure = IllegalStateException("boom"))

        // When
        val result = repository.send(report)

        // Then
        assertEquals(
            expected = AiContentReportResult.Failed(AiContentReportFailure.Unavailable),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a cancelled request WHEN sending THEN the cancellation goes on`() = runTest {
        // Given
        prepareScenario(failure = CancellationException("closed"))

        // When
        val result = runCatching { repository.send(report) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN the reported texts observed WHEN a report is sent THEN its text joins them`() = runTest {
        // Given
        prepareScenario()
        val emissions = mutableListOf<Set<ReportedAiContentModel>>()
        backgroundScope.launch { repository.observeReported().collect { emissions += it } }
        runCurrent()

        // When
        repository.send(report)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(emptySet(), setOf(reportedContent)),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN texts of two sources WHEN both are sent THEN each is remembered with its source`() = runTest {
        // Given
        prepareScenario()
        val chapterReport = report.copy(source = AiContentSource.CHAPTER_STUDY)

        // When
        repository.send(report)
        repository.send(chapterReport)

        // Then
        assertEquals(
            expected = setOf(
                reportedContent,
                reportedContent.copy(source = AiContentSource.CHAPTER_STUDY),
            ),
            actual = repository.observeReported().first(),
        )
    }

    @Test
    fun `GIVEN a report that failed WHEN observing the reported texts THEN it is not there`() = runTest {
        // Given
        prepareScenario(failure = IOException("Connection reset"))
        repository.send(report)

        // When
        val reported = repository.observeReported().first()

        // Then
        assertEquals(
            expected = emptySet(),
            actual = reported,
        )
    }

    @Test
    fun `GIVEN a text reported by one account WHEN another signs in THEN it sees none`() = runTest {
        // Given
        prepareScenario()
        repository.send(report)

        // When
        userId.value = OTHER_USER_ID

        // Then
        assertEquals(
            expected = emptySet(),
            actual = repository.observeReported().first(),
        )
    }

    @Test
    fun `GIVEN a reported text observed WHEN signing out and in again THEN it goes away and comes back`() = runTest {
        // Given
        prepareScenario()
        repository.send(report)
        val emissions = mutableListOf<Set<ReportedAiContentModel>>()
        backgroundScope.launch { repository.observeReported().collect { emissions += it } }
        runCurrent()

        // When
        listOf(null, USER_ID).forEach { id ->
            userId.value = id
            runCurrent()
        }

        // Then
        assertEquals(
            expected = listOf(setOf(reportedContent), emptySet(), setOf(reportedContent)),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN an account that changes meanwhile WHEN sending THEN the text stays with the one that sent it`() =
        runTest {
            // Given
            prepareScenario(onSend = { userId.value = OTHER_USER_ID })

            // When
            repository.send(report)

            // Then
            assertEquals(
                expected = emptySet(),
                actual = repository.observeReported().first(),
            )
            userId.value = USER_ID
            assertEquals(
                expected = setOf(reportedContent),
                actual = repository.observeReported().first(),
            )
        }

    @Test
    fun `GIVEN a session that could not refresh offline WHEN sending THEN says there is no connection`() = runTest {
        // Given
        prepareScenario(failure = IOException("no route"))
        failRefresh()

        // When
        val result = repository.send(report)

        // Then
        assertEquals(
            expected = AiContentReportResult.Failed(AiContentReportFailure.NoConnection),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a session that could not refresh WHEN the server refuses the report THEN the session has not ended`() =
        runTest {
            // Given
            prepareScenario(
                failure = createRestException(
                    status = HttpStatusCode.Unauthorized,
                    body = "{}",
                ),
            )
            failRefresh()

            // When
            val result = repository.send(report)

            // Then
            assertEquals(
                expected = AiContentReportResult.Failed(AiContentReportFailure.Unavailable),
                actual = result,
            )
        }

    @Test
    fun `GIVEN a session that heals meanwhile WHEN sending THEN the text belongs to its account`() = runTest {
        // Given
        prepareScenario(onSend = { userId.value = USER_ID })
        failRefresh()

        // When
        repository.send(report)

        // Then
        assertEquals(
            expected = setOf(reportedContent),
            actual = repository.observeReported().first(),
        )
    }

    @Test
    fun `GIVEN a reported text WHEN the session cannot refresh THEN it stays reported`() = runTest {
        // Given
        prepareScenario()
        repository.send(report)
        val emissions = mutableListOf<Set<ReportedAiContentModel>>()
        backgroundScope.launch { repository.observeReported().collect { emissions += it } }
        runCurrent()

        // When
        failRefresh()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(setOf(reportedContent)),
            actual = emissions,
        )
    }

    private fun failRefresh() {
        isRefreshFailing = true
        userId.value = null
    }

    private fun prepareScenario(
        signedInUserId: String? = USER_ID,
        language: Language = Language.ENGLISH,
        failure: Throwable? = null,
        onSend: () -> Unit = {},
    ) {
        userId = MutableStateFlow(signedInUserId)
        remoteDataSource = FakeAiContentReportRemoteDataSource(
            failure = failure,
            onSend = onSend,
        )
        repository = AiContentReportRepositoryImpl(
            remoteDataSource = remoteDataSource,
            requestMapper = AiContentReportRequestMapper(),
            failureMapper = AiContentReportFailureMapper(),
            getAppLanguageFlow = { flowOf(language) },
            observeAuthenticatedUserId = { userId },
            observeSettledUserId = { userId.filter { id -> id != null || !isRefreshFailing } },
            isSignedOut = { userId.value == null && !isRefreshFailing },
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val OTHER_USER_ID = "user-2"
    }
}

private class FakeAiContentReportRemoteDataSource(
    private val failure: Throwable?,
    private val onSend: () -> Unit,
) : AiContentReportRemoteDataSource {
    val requests = mutableListOf<AiContentReportRequestDto>()

    override suspend fun send(request: AiContentReportRequestDto) {
        requests += request
        onSend()
        failure?.let { throw it }
    }
}
