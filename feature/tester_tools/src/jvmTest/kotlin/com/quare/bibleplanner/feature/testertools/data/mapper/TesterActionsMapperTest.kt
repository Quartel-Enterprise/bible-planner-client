package com.quare.bibleplanner.feature.testertools.data.mapper

import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsRequestDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsResponseDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterQuotaUsageDto
import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionFailure
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuotaUsageModel
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.exceptions.UnknownRestException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TesterActionsMapperTest {
    private val mapper = TesterActionsMapper()
    private val wireNames = mapOf(
        TesterQuota.DAY_STUDY to "day_study",
        TesterQuota.CHAPTER_STUDY to "chapter_study",
        TesterQuota.CHAPTER_LISTENING to "chapter_listening",
        TesterQuota.CHAT to "chat",
        TesterQuota.REWARDED_STUDY to "rewarded_study",
    )

    @Test
    fun `GIVEN the status action WHEN mapping the request THEN it asks for the status of no allowance`() {
        // Given
        val action = TesterAction.ReadStatus

        // When
        val request = mapper.toRequest(
            action = action,
            utcOffsetMinutes = -180,
        )

        // Then
        assertEquals(
            expected = TesterActionsRequestDto(
                action = "status",
                quota = null,
                utcOffsetMinutes = -180,
            ),
            actual = request,
        )
    }

    @Test
    fun `GIVEN a reset of each allowance WHEN mapping the requests THEN each asks to reset its wire name`() {
        // Given
        val actions = TesterQuota.entries.map(TesterAction::Reset)

        // When
        val requests = actions.map { action ->
            mapper.toRequest(
                action = action,
                utcOffsetMinutes = 60,
            )
        }

        // Then
        assertEquals(
            expected = TesterQuota.entries.map { quota ->
                TesterActionsRequestDto(
                    action = "reset",
                    quota = wireNames.getValue(quota),
                    utcOffsetMinutes = 60,
                )
            },
            actual = requests,
        )
    }

    @Test
    fun `GIVEN a reset of everything WHEN mapping the request THEN it asks to reset all`() {
        // Given
        val action = TesterAction.ResetAll

        // When
        val request = mapper.toRequest(
            action = action,
            utcOffsetMinutes = 0,
        )

        // Then
        assertEquals(
            expected = TesterActionsRequestDto(
                action = "reset",
                quota = "all",
                utcOffsetMinutes = 0,
            ),
            actual = request,
        )
    }

    @Test
    fun `GIVEN spending each allowance WHEN mapping the requests THEN each asks to exhaust its wire name`() {
        // Given
        val actions = TesterQuota.entries.map(TesterAction::Exhaust)

        // When
        val requests = actions.map { action ->
            mapper.toRequest(
                action = action,
                utcOffsetMinutes = 330,
            )
        }

        // Then
        assertEquals(
            expected = TesterQuota.entries.map { quota ->
                TesterActionsRequestDto(
                    action = "exhaust",
                    quota = wireNames.getValue(quota),
                    utcOffsetMinutes = 330,
                )
            },
            actual = requests,
        )
    }

    @Test
    fun `GIVEN an answer with every allowance WHEN mapping it THEN each shows what it used and its limit`() {
        // Given
        val response = TesterActionsResponseDto(
            isPro = false,
            quotas = TesterQuota.entries.mapIndexed { index, quota ->
                TesterQuotaUsageDto(
                    quota = wireNames.getValue(quota),
                    used = index,
                    limit = index + 10,
                )
            },
        )

        // When
        val models = mapper.toModels(response)

        // Then
        assertEquals(
            expected = TesterQuota.entries.mapIndexed { index, quota ->
                TesterQuotaUsageModel(
                    quota = quota,
                    used = index,
                    limit = index + 10,
                )
            },
            actual = models,
        )
    }

    @Test
    fun `GIVEN an answer with an allowance this build does not know WHEN mapping it THEN leaves only that one out`() {
        // Given
        val response = TesterActionsResponseDto(
            isPro = false,
            quotas = listOf(
                TesterQuotaUsageDto(
                    quota = "chat",
                    used = 2,
                    limit = 10,
                ),
                TesterQuotaUsageDto(
                    quota = "sermon_notes",
                    used = 1,
                    limit = 1,
                ),
                TesterQuotaUsageDto(
                    quota = "all",
                    used = 3,
                    limit = 4,
                ),
                TesterQuotaUsageDto(
                    quota = "day_study",
                    used = 0,
                    limit = 3,
                ),
            ),
        )

        // When
        val models = mapper.toModels(response)

        // Then
        assertEquals(
            expected = listOf(
                TesterQuotaUsageModel(
                    quota = TesterQuota.CHAT,
                    used = 2,
                    limit = 10,
                ),
                TesterQuotaUsageModel(
                    quota = TesterQuota.DAY_STUDY,
                    used = 0,
                    limit = 3,
                ),
            ),
            actual = models,
        )
    }

    @Test
    fun `GIVEN an answer with no allowance WHEN mapping it THEN there is none`() {
        // Given
        val response = TesterActionsResponseDto(
            isPro = false,
            quotas = emptyList(),
        )

        // When
        val models = mapper.toModels(response)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = models,
        )
    }

    @Test
    fun `GIVEN the server says the account is not a test one WHEN mapping the failure THEN it is not a test account`() =
        runTest {
            // Given
            val exception = createRestException(
                status = HttpStatusCode.Forbidden,
                body = """{"error":"Not a test account","code":"NOT_A_TEST_ACCOUNT"}""",
            )

            // When
            val failure = mapper.toFailure(exception)

            // Then
            assertEquals(
                expected = TesterActionFailure.NOT_A_TEST_ACCOUNT,
                actual = failure,
            )
        }

    @Test
    fun `GIVEN the server refuses for another reason WHEN mapping the failures THEN it is unavailable`() = runTest {
        // Given
        val exceptions = listOf(
            createRestException(
                status = HttpStatusCode.Forbidden,
                body = """{"error":"Forbidden","code":"APP_CHECK_FAILED"}""",
            ),
            createRestException(
                status = HttpStatusCode.Unauthorized,
                body = """{"error":"session_revoked"}""",
            ),
            createRestException(
                status = HttpStatusCode.BadRequest,
                body = """{"error":"Unknown quota"}""",
            ),
            createRestException(
                status = HttpStatusCode.InternalServerError,
                body = "Internal Server Error",
            ),
        )

        // When
        val failures = exceptions.map(mapper::toFailure)

        // Then
        assertEquals(
            expected = List(4) { TesterActionFailure.UNAVAILABLE },
            actual = failures,
        )
    }

    @Test
    fun `GIVEN requests that never reached the server WHEN mapping the failures THEN there is no connection`() {
        // Given
        val exceptions = listOf(
            HttpRequestException(
                message = "Unable to resolve host",
                request = HttpRequestBuilder(),
            ),
            IOException("Connection reset"),
        )

        // When
        val failures = exceptions.map(mapper::toFailure)

        // Then
        assertEquals(
            expected = List(2) { TesterActionFailure.NO_CONNECTION },
            actual = failures,
        )
    }

    @Test
    fun `GIVEN a request that timed out WHEN mapping the failure THEN it is unavailable`() {
        // Given
        val exception = HttpRequestTimeoutException(
            url = "https://project.supabase.co/functions/v1/tester-actions",
            timeoutMillis = 10_000L,
        )

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(
            expected = TesterActionFailure.UNAVAILABLE,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN an unexpected error WHEN mapping the failure THEN it is unavailable`() {
        // Given
        val exception = IllegalStateException("boom")

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(
            expected = TesterActionFailure.UNAVAILABLE,
            actual = failure,
        )
    }

    // A RestException needs a real response; its error is the body of the function, as Functions reports it.
    private suspend fun createRestException(
        status: HttpStatusCode,
        body: String,
    ): RestException = UnknownRestException(
        error = body,
        response = HttpClient(
            MockEngine {
                respond(
                    content = body,
                    status = status,
                )
            },
        ).post("https://project.supabase.co/functions/v1/tester-actions"),
    )
}
