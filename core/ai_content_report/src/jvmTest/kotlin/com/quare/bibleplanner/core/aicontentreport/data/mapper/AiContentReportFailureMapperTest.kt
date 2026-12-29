package com.quare.bibleplanner.core.aicontentreport.data.mapper

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.aicontentreport.fake.createRestException
import com.quare.bibleplanner.core.user.domain.exception.NotSignedInException
import com.quare.bibleplanner.core.user.domain.exception.SessionRenewalException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AiContentReportFailureMapperTest {
    private val mapper = AiContentReportFailureMapper()

    @Test
    fun `GIVEN the daily limit reached WHEN mapping THEN carries the limit of the server`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.TooManyRequests,
            body = """{"code":"REPORT_LIMIT_REACHED","daily_limit":25}""",
        )

        // When
        val failure = mapper.map(exception)

        // Then
        assertEquals(
            expected = AiContentReportFailure.LimitReached(dailyLimit = 25),
            actual = failure,
        )
    }

    @Test
    fun `GIVEN the daily limit reached with no usable number WHEN mapping THEN the limit is 10`() = runTest {
        // Given
        val exceptions = listOf(
            """{"code":"REPORT_LIMIT_REACHED"}""",
            """{"code":"REPORT_LIMIT_REACHED","daily_limit":null}""",
            """{"code":"REPORT_LIMIT_REACHED","daily_limit":"many"}""",
        ).map { body ->
            createRestException(
                status = HttpStatusCode.TooManyRequests,
                body = body,
            )
        }

        // When
        val failures = exceptions.map(mapper::map)

        // Then
        assertEquals(
            expected = List(3) { AiContentReportFailure.LimitReached(dailyLimit = 10) },
            actual = failures,
        )
    }

    @Test
    fun `GIVEN a 429 that is not the daily limit WHEN mapping THEN it is unavailable`() = runTest {
        // Given
        val exceptions = listOf(
            """{"code":"TOO_MANY_REQUESTS","daily_limit":10}""",
            """{"error":"Slow down"}""",
            "Too Many Requests",
        ).map { body ->
            createRestException(
                status = HttpStatusCode.TooManyRequests,
                body = body,
            )
        }

        // When
        val failures = exceptions.map(mapper::map)

        // Then
        assertEquals(
            expected = List(3) { AiContentReportFailure.Unavailable },
            actual = failures,
        )
    }

    @Test
    fun `GIVEN a 401 WHEN mapping THEN the session ended`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.Unauthorized,
            body = """{"error":"Invalid JWT"}""",
        )

        // When
        val failure = mapper.map(exception)

        // Then
        assertEquals(
            expected = AiContentReportFailure.SessionEnded,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN a session the server refuses to renew WHEN mapping THEN the session ended`() {
        // Given
        val exception = NotSignedInException()

        // When
        val failure = mapper.map(exception)

        // Then
        assertEquals(
            expected = AiContentReportFailure.SessionEnded,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN a bad request or a server error WHEN mapping THEN it is unavailable`() = runTest {
        // Given
        val exceptions = listOf(HttpStatusCode.BadRequest, HttpStatusCode.InternalServerError).map { status ->
            createRestException(
                status = status,
                body = """{"error":"Something failed"}""",
            )
        }

        // When
        val failures = exceptions.map(mapper::map)

        // Then
        assertEquals(
            expected = List(2) { AiContentReportFailure.Unavailable },
            actual = failures,
        )
    }

    @Test
    fun `GIVEN no network WHEN mapping THEN there is no connection`() {
        // Given
        val exceptions = listOf(
            HttpRequestException(
                message = "Unable to resolve host",
                request = HttpRequestBuilder(),
            ),
            IOException("Connection reset"),
        )

        // When
        val failures = exceptions.map(mapper::map)

        // Then
        assertEquals(
            expected = List(2) { AiContentReportFailure.NoConnection },
            actual = failures,
        )
    }

    @Test
    fun `GIVEN a request that timed out WHEN mapping THEN it is unavailable`() {
        // Given
        val exception = HttpRequestTimeoutException(
            url = "https://project.supabase.co/functions/v1/report-ai-content",
            timeoutMillis = 10_000L,
        )

        // When
        val failure = mapper.map(exception)

        // Then
        assertEquals(
            expected = AiContentReportFailure.Unavailable,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN an unexpected error WHEN mapping THEN it is unavailable`() {
        // Given
        val exceptions = listOf(SessionRenewalException(), IllegalStateException("boom"))

        // When
        val failures = exceptions.map(mapper::map)

        // Then
        assertEquals(
            expected = List(2) { AiContentReportFailure.Unavailable },
            actual = failures,
        )
    }
}
