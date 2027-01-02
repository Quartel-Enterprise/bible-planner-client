package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.exceptions.UnknownRestException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeFailureMapperTest {
    private var cause: ConnectionFailureCause? = null
    private val mapper = EpisodeFailureMapper(findConnectionFailureCause = { cause })

    @Test
    fun `GIVEN the function asks for a login WHEN mapping THEN login is required`() = runTest {
        // Given
        val exception = functionRefusal("""{"error":"login_required"}""")

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.LOGIN_REQUIRED, failure)
    }

    @Test
    fun `GIVEN the function asks for Pro WHEN mapping THEN Pro is required`() = runTest {
        // Given
        val exception = functionRefusal("""{"error":"pro_required"}""")

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.PRO_REQUIRED, failure)
    }

    @Test
    fun `GIVEN the function finds nothing WHEN mapping THEN it is not found`() = runTest {
        // Given
        val exception = functionRefusal("""{"error":"not_found"}""")

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.NOT_FOUND, failure)
    }

    @Test
    fun `GIVEN the function rejects the App Check token WHEN mapping THEN it is an App Check rejection`() = runTest {
        // Given
        val exception = functionRefusal("""{"error":"app_check_failed"}""")

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.APP_CHECK_REJECTED, failure)
    }

    @Test
    fun `GIVEN a refusal whose body is not JSON WHEN mapping THEN it is unavailable`() = runTest {
        // Given
        val exception = functionRefusal("Internal Server Error")

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.UNAVAILABLE, failure)
    }

    @Test
    fun `GIVEN a device with no network WHEN a request fails THEN there is no connection`() = runTest {
        // Given
        cause = ConnectionFailureCause.OFFLINE
        val exception = HttpRequestException(
            message = "Unable to resolve host",
            request = HttpRequestBuilder(),
        )

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.NO_CONNECTION, failure)
    }

    @Test
    fun `GIVEN a network WHEN the connection breaks THEN nobody answered`() = runTest {
        // Given
        cause = ConnectionFailureCause.UNCONFIRMED
        val exception = IOException("Connection reset")

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.NO_ANSWER, failure)
    }

    @Test
    fun `GIVEN a network WHEN the request times out THEN nobody answered`() = runTest {
        // Given
        cause = ConnectionFailureCause.UNCONFIRMED
        val exception = HttpRequestTimeoutException(
            url = "https://media.test/timeline.json",
            timeoutMillis = 10_000L,
        )

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.NO_ANSWER, failure)
    }

    @Test
    fun `GIVEN a file the Worker does not have WHEN mapping THEN it is not found`() = runTest {
        // Given
        val exception = EpisodeDownloadException(404)

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.NOT_FOUND, failure)
    }

    @Test
    fun `GIVEN a Worker server error WHEN mapping THEN the server is in trouble`() = runTest {
        // Given
        val exception = EpisodeDownloadException(500)

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.SERVER_TROUBLE, failure)
    }

    @Test
    fun `GIVEN every cause of the connection WHEN a request fails THEN each has its own failure`() = runTest {
        // Given
        val expected = mapOf(
            ConnectionFailureCause.SERVER to EpisodeFailureModel.SERVER_TROUBLE,
            ConnectionFailureCause.OFFLINE to EpisodeFailureModel.NO_CONNECTION,
            ConnectionFailureCause.UNCONFIRMED to EpisodeFailureModel.NO_ANSWER,
            ConnectionFailureCause.SLOW_NETWORK to EpisodeFailureModel.SLOW_NETWORK,
            ConnectionFailureCause.CAPTIVE_PORTAL to EpisodeFailureModel.CAPTIVE_PORTAL,
            ConnectionFailureCause.WRONG_CLOCK to EpisodeFailureModel.WRONG_CLOCK,
        )

        // When
        val failures = ConnectionFailureCause.entries.associateWith { current ->
            cause = current
            mapper.toFailure(IOException("Connection reset"))
        }

        // Then
        assertEquals(expected, failures)
    }

    @Test
    fun `GIVEN an unexpected error WHEN mapping THEN it is unavailable`() = runTest {
        // Given
        val exception = IllegalStateException("boom")

        // When
        val failure = mapper.toFailure(exception)

        // Then
        assertEquals(EpisodeFailureModel.UNAVAILABLE, failure)
    }

    // Why: a RestException needs a real response; the error is the function body, as Functions reports it.
    private suspend fun functionRefusal(body: String): RestException {
        val response = HttpClient(
            MockEngine {
                respond(
                    content = body,
                    status = HttpStatusCode.Forbidden,
                )
            },
        ).get("https://project.supabase.co/functions/v1/get-episode-access")
        return UnknownRestException(
            error = body,
            response = response,
        )
    }
}
