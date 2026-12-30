package com.quare.bibleplanner.core.devsignin.data.datasource

import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInRequestDto
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInResponseDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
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

internal class DevSignInRemoteDataSourceImplTest {
    private lateinit var dataSource: DevSignInRemoteDataSourceImpl
    private lateinit var client: SupabaseClient
    private lateinit var requests: MutableList<RecordedRequest>

    @Test
    fun `GIVEN the secret and an account WHEN asking for a sign-in THEN posts both and reads the token hash`() =
        runTest {
            // Given
            prepareScenario(
                body = """{"token_hash":"token-hash","type":"email"}""",
                status = HttpStatusCode.OK,
            )

            // When
            val response = dataSource.fetchSignIn(
                DevSignInRequestDto(
                    secret = "dev-secret",
                    account = "pro",
                ),
            )

            // Then
            assertEquals(
                expected = DevSignInResponseDto("token-hash"),
                actual = response,
            )
            val request = requests.single()
            assertEquals(
                expected = "POST",
                actual = request.method,
            )
            assertEquals(
                expected = "/functions/v1/dev-sign-in",
                actual = request.path,
            )
            assertEquals(
                expected = Json.parseToJsonElement("""{"secret":"dev-secret","account":"pro"}"""),
                actual = request.body,
            )
        }

    @Test
    fun `GIVEN a wrong secret WHEN asking for a sign-in THEN fails with the status of the function`() = runTest {
        // Given
        prepareScenario(
            body = """{"error":"Unauthorized"}""",
            status = HttpStatusCode.Unauthorized,
        )

        // When
        val result = runCatching {
            dataSource.fetchSignIn(
                DevSignInRequestDto(
                    secret = "wrong-secret",
                    account = "free",
                ),
            )
        }

        // Then
        val exception = assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = 401,
            actual = exception.statusCode,
        )
    }

    @Test
    fun `GIVEN an unknown account WHEN asking for a sign-in THEN fails with the status of the function`() = runTest {
        // Given
        prepareScenario(
            body = """{"error":"Unknown account"}""",
            status = HttpStatusCode.NotFound,
        )

        // When
        val result = runCatching {
            dataSource.fetchSignIn(
                DevSignInRequestDto(
                    secret = "dev-secret",
                    account = "admin",
                ),
            )
        }

        // Then
        val exception = assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = 404,
            actual = exception.statusCode,
        )
    }

    @Test
    fun `GIVEN too many requests WHEN asking for a sign-in THEN fails with the status of the function`() = runTest {
        // Given
        prepareScenario(
            body = """{"error":"Too many requests"}""",
            status = HttpStatusCode.TooManyRequests,
        )

        // When
        val result = runCatching {
            dataSource.fetchSignIn(
                DevSignInRequestDto(
                    secret = "dev-secret",
                    account = "free",
                ),
            )
        }

        // Then
        val exception = assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = 429,
            actual = exception.statusCode,
        )
    }

    @Test
    fun `GIVEN a token hash WHEN signing in THEN verifies it as an email token and starts a session`() = runTest {
        // Given
        prepareScenario(
            body = """{"access_token":"test-token","refresh_token":"test-refresh","expires_in":3600,""" +
                """"token_type":"bearer","user":{"id":"user-1","aud":"authenticated"}}""",
            status = HttpStatusCode.OK,
        )

        // When
        dataSource.signIn("token-hash")

        // Then
        val request = requests.single()
        assertEquals(
            expected = "POST",
            actual = request.method,
        )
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
            expected = "test-token",
            actual = client.auth.currentAccessTokenOrNull(),
        )
    }

    @Test
    fun `GIVEN a spent token hash WHEN signing in THEN fails with the refusal and starts no session`() = runTest {
        // Given
        prepareScenario(
            body = """{"code":403,"error_code":"otp_expired","msg":"Email link is invalid or has expired"}""",
            status = HttpStatusCode.Forbidden,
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

    private class RecordedRequest(
        val method: String,
        val path: String,
        val body: JsonObject,
    )

    private suspend fun prepareScenario(
        body: String,
        status: HttpStatusCode,
    ) {
        requests = mutableListOf()
        val recorded = requests
        client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine(
                MockEngineConfig().apply {
                    dispatcher = Dispatchers.Unconfined
                    addHandler { request ->
                        recorded += RecordedRequest(
                            method = request.method.value,
                            path = request.url.encodedPath,
                            body = Json
                                .parseToJsonElement(request.body.toByteArray().decodeToString())
                                .jsonObject,
                        )
                        respond(
                            content = body,
                            status = status,
                            headers = headersOf(
                                name = HttpHeaders.ContentType,
                                value = "application/json",
                            ),
                        )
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
        dataSource = DevSignInRemoteDataSourceImpl(
            functions = client.functions,
            auth = client.auth,
            // The settings of the app's own Json (jsonReaderModule).
            json = Json { ignoreUnknownKeys = true },
        )
    }
}
