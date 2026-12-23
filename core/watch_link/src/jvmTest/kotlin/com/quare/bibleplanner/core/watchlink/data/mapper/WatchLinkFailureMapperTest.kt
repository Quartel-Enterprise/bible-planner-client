package com.quare.bibleplanner.core.watchlink.data.mapper

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.fake.createRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class WatchLinkFailureMapperTest {
    private val mapper = WatchLinkFailureMapper()
    private val unreachableServer = HttpRequestException(
        message = "Unable to resolve host",
        request = HttpRequestBuilder(),
    )
    private val timeout = HttpRequestTimeoutException(
        url = "https://project.supabase.co/functions/v1/watch-link-approve",
        timeoutMillis = 10_000L,
    )

    @Test
    fun `GIVEN a wrong or expired code WHEN mapping the approval THEN the code is invalid`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.NotFound,
            body = """{"error":"Wrong or expired code","code":"INVALID_CODE"}""",
        )

        // When
        val failure = mapper.toApprovalFailure(exception)

        // Then
        assertEquals(
            expected = WatchLinkApprovalFailure.INVALID_CODE,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN too many codes tried WHEN mapping the approval THEN there were too many attempts`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.TooManyRequests,
            body = """{"error":"Too many codes tried","code":"TOO_MANY_ATTEMPTS"}""",
        )

        // When
        val failure = mapper.toApprovalFailure(exception)

        // Then
        assertEquals(
            expected = WatchLinkApprovalFailure.TOO_MANY_ATTEMPTS,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN an account with no email WHEN mapping the approval THEN the account has no email`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.Conflict,
            body = """{"error":"This account has no email address","code":"ACCOUNT_WITHOUT_EMAIL"}""",
        )

        // When
        val failure = mapper.toApprovalFailure(exception)

        // Then
        assertEquals(
            expected = WatchLinkApprovalFailure.ACCOUNT_WITHOUT_EMAIL,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN a session signed out elsewhere WHEN mapping the approval THEN it is unavailable`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.Unauthorized,
            body = """{"error":"session_revoked"}""",
        )

        // When
        val failure = mapper.toApprovalFailure(exception)

        // Then
        assertEquals(
            expected = WatchLinkApprovalFailure.UNAVAILABLE,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN a server error that is not JSON WHEN mapping the approval THEN it is unavailable`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.InternalServerError,
            body = "Internal Server Error",
        )

        // When
        val failure = mapper.toApprovalFailure(exception)

        // Then
        assertEquals(
            expected = WatchLinkApprovalFailure.UNAVAILABLE,
            actual = failure,
        )
    }

    @Test
    fun `GIVEN no network WHEN mapping the approval THEN there is no connection`() {
        // Given
        val exceptions = listOf(unreachableServer, IOException("Connection reset"))

        // When
        val failures = exceptions.map(mapper::toApprovalFailure)

        // Then
        assertEquals(
            expected = List(2) { WatchLinkApprovalFailure.NO_CONNECTION },
            actual = failures,
        )
    }

    @Test
    fun `GIVEN a slow server or an unexpected error WHEN mapping the approval THEN it is unavailable`() {
        // Given
        val exceptions = listOf(timeout, IllegalStateException("boom"))

        // When
        val failures = exceptions.map(mapper::toApprovalFailure)

        // Then
        assertEquals(
            expected = List(2) { WatchLinkApprovalFailure.UNAVAILABLE },
            actual = failures,
        )
    }

    @Test
    fun `GIVEN the server says the link is gone WHEN checking a poll THEN the link expired`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.Gone,
            body = """{"error":"This code expired or was already used","code":"LINK_EXPIRED"}""",
        )

        // When
        val isExpired = mapper.isLinkExpired(exception)

        // Then
        assertTrue(isExpired)
    }

    @Test
    fun `GIVEN a poll that failed for a passing reason WHEN checking it THEN the link did not expire`() = runTest {
        // Given
        val exceptions = listOf(
            createRestException(
                status = HttpStatusCode.TooManyRequests,
                body = """{"error":"Polling too often","code":"TOO_MANY_REQUESTS"}""",
            ),
            createRestException(
                status = HttpStatusCode.InternalServerError,
                body = "Internal Server Error",
            ),
            unreachableServer,
            timeout,
        )

        // When
        val answers = exceptions.map(mapper::isLinkExpired)

        // Then
        assertEquals(
            expected = List(4) { false },
            actual = answers,
        )
    }

    @Test
    fun `GIVEN requests that never reached the server WHEN checking them THEN there is no connection`() {
        // Given
        val exceptions = listOf(unreachableServer, IOException("Connection reset"))

        // When
        val answers = exceptions.map(mapper::isNoConnection)

        // Then
        assertEquals(
            expected = List(2) { true },
            actual = answers,
        )
    }

    @Test
    fun `GIVEN a server that answered or was too slow WHEN checking THEN the connection is not to blame`() = runTest {
        // Given
        val exceptions = listOf(
            createRestException(
                status = HttpStatusCode.InternalServerError,
                body = "Internal Server Error",
            ),
            timeout,
            IllegalStateException("boom"),
        )

        // When
        val answers = exceptions.map(mapper::isNoConnection)

        // Then
        assertEquals(
            expected = List(3) { false },
            actual = answers,
        )
    }

    @Test
    fun `GIVEN client errors other than a rate limit WHEN checking a sign-in THEN the token was refused`() = runTest {
        // Given
        val exceptions = listOf(
            HttpStatusCode.BadRequest,
            HttpStatusCode.Forbidden,
            HttpStatusCode.UnprocessableEntity,
        ).map { status ->
            createRestException(
                status = status,
                body = "otp_expired",
            )
        }

        // When
        val answers = exceptions.map(mapper::isSignInRefused)

        // Then
        assertEquals(
            expected = List(3) { true },
            actual = answers,
        )
    }

    @Test
    fun `GIVEN a rate limited sign-in WHEN checking it THEN the token was not refused`() = runTest {
        // Given
        val exception = createRestException(
            status = HttpStatusCode.TooManyRequests,
            body = "over_request_rate_limit",
        )

        // When
        val isRefused = mapper.isSignInRefused(exception)

        // Then
        assertFalse(isRefused)
    }

    @Test
    fun `GIVEN a server error or no network WHEN checking a sign-in THEN the token was not refused`() = runTest {
        // Given
        val exceptions = listOf(
            createRestException(
                status = HttpStatusCode.InternalServerError,
                body = "unexpected_failure",
            ),
            unreachableServer,
            timeout,
        )

        // When
        val answers = exceptions.map(mapper::isSignInRefused)

        // Then
        assertEquals(
            expected = List(3) { false },
            actual = answers,
        )
    }
}
