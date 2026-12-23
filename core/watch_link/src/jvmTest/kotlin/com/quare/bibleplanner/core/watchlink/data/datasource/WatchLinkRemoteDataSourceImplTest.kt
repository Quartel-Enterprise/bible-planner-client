package com.quare.bibleplanner.core.watchlink.data.datasource

import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartResponseDto
import com.quare.bibleplanner.core.watchlink.fake.createFreshSessionRunner
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

internal class WatchLinkRemoteDataSourceImplTest {
    private lateinit var dataSource: WatchLinkRemoteDataSourceImpl
    private lateinit var client: SupabaseClient
    private lateinit var requests: MutableList<RecordedRequest>
    private var renewals = 0

    @Test
    fun `GIVEN a watch WHEN starting a link THEN sends its name and platform and reads the link`() = runTest {
        // Given
        prepareScenario(
            Answer(
                """{"code":"K7M2QD","poll_token":"poll-token","expires_at":"2026-12-23T12:05:00.000Z",""" +
                    """"expires_in_seconds":300,"poll_interval_seconds":3}""",
            ),
        )

        // When
        val response = dataSource.start(
            WatchLinkStartRequestDto(
                deviceName = "Pixel Watch 3",
                platform = "wearos",
            ),
        )

        // Then
        assertEquals(
            expected = WatchLinkStartResponseDto(
                code = "K7M2QD",
                pollToken = "poll-token",
                expiresInSeconds = 300,
                pollIntervalSeconds = 3,
            ),
            actual = response,
        )
        assertRequest(
            path = "/functions/v1/watch-link-start",
            body = """{"device_name":"Pixel Watch 3","platform":"wearos"}""",
        )
    }

    @Test
    fun `GIVEN a code nobody approved yet WHEN exchanging THEN there is no token`() = runTest {
        // Given
        prepareScenario(Answer("""{"status":"pending"}"""))

        // When
        val response = dataSource.fetchExchange(WatchLinkExchangeRequestDto("poll-token"))

        // Then
        assertNull(response.tokenHash)
    }

    @Test
    fun `GIVEN an approved code WHEN exchanging THEN sends the poll token and reads the token hash`() = runTest {
        // Given
        prepareScenario(Answer("""{"status":"approved","email":"someone@example.com","token_hash":"token-hash"}"""))

        // When
        val response = dataSource.fetchExchange(WatchLinkExchangeRequestDto("poll-token"))

        // Then
        assertEquals(
            expected = WatchLinkExchangeResponseDto("token-hash"),
            actual = response,
        )
        assertRequest(
            path = "/functions/v1/watch-link-exchange",
            body = """{"poll_token":"poll-token"}""",
        )
    }

    @Test
    fun `GIVEN a link that is gone WHEN exchanging THEN fails with the status and body of the server`() = runTest {
        // Given
        val body = """{"error":"This code expired or was already used","code":"LINK_EXPIRED"}"""
        prepareScenario(
            Answer(
                body = body,
                status = HttpStatusCode.Gone,
            ),
        )

        // When
        val result = runCatching { dataSource.fetchExchange(WatchLinkExchangeRequestDto("poll-token")) }

        // Then
        val exception = assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = 410,
            actual = exception.statusCode,
        )
        assertEquals(
            expected = body,
            actual = exception.error,
        )
    }

    @Test
    fun `GIVEN the code of a watch WHEN approving it THEN sends the code and reads the name of the watch`() = runTest {
        // Given
        prepareScenario(Answer(APPROVED_BODY))

        // When
        val response = dataSource.fetchApproval(WatchLinkApproveRequestDto("k7m 2qd"))

        // Then
        assertEquals(
            expected = WatchLinkApproveResponseDto("Pixel Watch 3"),
            actual = response,
        )
        assertRequest(
            path = "/functions/v1/watch-link-approve",
            body = """{"code":"k7m 2qd"}""",
        )
    }

    @Test
    fun `GIVEN an access token that ran out WHEN approving a code THEN renews the session and sends it again`() =
        runTest {
            // Given
            prepareScenario(
                Answer(
                    body = """{"error":"Invalid JWT"}""",
                    status = HttpStatusCode.Unauthorized,
                ),
                Answer(APPROVED_BODY),
            )
            client.auth.importSession(
                session = UserSession(
                    accessToken = "access-token",
                    refreshToken = "refresh-token",
                    expiresIn = 3600,
                    tokenType = "bearer",
                    user = UserInfo(
                        aud = "authenticated",
                        id = "user-1",
                    ),
                ),
                autoRefresh = false,
            )

            // When
            val response = dataSource.fetchApproval(WatchLinkApproveRequestDto("K7M2QD"))

            // Then
            assertEquals(
                expected = WatchLinkApproveResponseDto("Pixel Watch 3"),
                actual = response,
            )
            assertEquals(
                expected = 1,
                actual = renewals,
            )
            assertEquals(
                expected = 2,
                actual = requests.size,
            )
        }

    @Test
    fun `GIVEN a token hash WHEN signing in THEN verifies it as an email token and starts a session`() = runTest {
        // Given
        prepareScenario(
            Answer(
                """{"access_token":"watch-token","refresh_token":"watch-refresh","expires_in":3600,""" +
                    """"token_type":"bearer","user":{"id":"user-1","aud":"authenticated"}}""",
            ),
        )

        // When
        dataSource.signIn("token-hash")

        // Then
        val request = requests.single()
        assertEquals(
            expected = "/auth/v1/verify",
            actual = request.path,
        )
        assertEquals(
            expected = "email",
            actual = request.body["type"]?.jsonPrimitive?.content,
        )
        assertEquals(
            expected = "token-hash",
            actual = request.body["token_hash"]?.jsonPrimitive?.content,
        )
        assertEquals(
            expected = "watch-token",
            actual = client.auth.currentAccessTokenOrNull(),
        )
    }

    @Test
    fun `GIVEN a spent token hash WHEN signing in THEN fails with the refusal and starts no session`() = runTest {
        // Given
        prepareScenario(
            Answer(
                body = """{"code":403,"error_code":"otp_expired","msg":"Email link is invalid or has expired"}""",
                status = HttpStatusCode.Forbidden,
            ),
        )

        // When
        val result = runCatching { dataSource.signIn("token-hash") }

        // Then
        val exception = assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = 403,
            actual = exception.statusCode,
        )
        assertNull(client.auth.currentSessionOrNull())
    }

    private fun assertRequest(
        path: String,
        body: String,
    ) {
        val request = requests.single()
        assertEquals(
            expected = path,
            actual = request.path,
        )
        assertEquals(
            expected = Json.parseToJsonElement(body),
            actual = request.body,
        )
    }

    private class Answer(
        val body: String,
        val status: HttpStatusCode = HttpStatusCode.OK,
    )

    private class RecordedRequest(
        val path: String,
        val body: JsonObject,
    )

    private suspend fun prepareScenario(vararg answers: Answer) {
        requests = mutableListOf()
        val recorded = requests
        client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine(
                MockEngineConfig().apply {
                    dispatcher = Dispatchers.Unconfined
                    answers.forEach { answer ->
                        addHandler { request ->
                            recorded += RecordedRequest(
                                path = request.url.encodedPath,
                                body = Json
                                    .parseToJsonElement(request.body.toByteArray().decodeToString())
                                    .jsonObject,
                            )
                            respond(
                                content = answer.body,
                                status = answer.status,
                                headers = headersOf(
                                    name = HttpHeaders.ContentType,
                                    value = "application/json",
                                ),
                            )
                        }
                    }
                },
            )
            install(Auth) {
                alwaysAutoRefresh = false
                autoLoadFromStorage = false
                autoSaveToStorage = false
                enableLifecycleCallbacks = false
                sessionManager = MemorySessionManager()
                codeVerifierCache = MemoryCodeVerifierCache()
            }
            install(Functions)
        }
        // Auth's background setupPlatform() moves Initializing to NotAuthenticated and can overwrite a new session.
        client.auth.awaitInitialization()
        dataSource = WatchLinkRemoteDataSourceImpl(
            functions = client.functions,
            auth = client.auth,
            // The settings of the app's own Json (jsonReaderModule).
            json = Json { ignoreUnknownKeys = true },
            freshSessionRunner = createFreshSessionRunner(
                auth = client.auth,
                checkRemoteSessionState = {
                    renewals++
                    RemoteSessionState.ACTIVE
                },
            ),
        )
    }

    private companion object {
        const val APPROVED_BODY = """{"device_name":"Pixel Watch 3","platform":"wearos"}"""
    }
}
