package com.quare.bibleplanner.core.aicontentreport.data.datasource

import com.quare.bibleplanner.core.aicontentreport.data.dto.AiContentReportRequestDto
import com.quare.bibleplanner.core.aicontentreport.fake.createFreshSessionRunner
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class AiContentReportRemoteDataSourceImplTest {
    private val request = AiContentReportRequestDto(
        source = "ai_chat",
        reference = "Genesis 1",
        reason = "other",
        comment = "Out of place",
        content = "The \"answer\"\nin two lines",
        language = "pt-BR",
    )
    private val unauthorized = Answer(
        body = """{"error":"Invalid JWT"}""",
        status = HttpStatusCode.Unauthorized,
    )
    private lateinit var dataSource: AiContentReportRemoteDataSourceImpl
    private lateinit var client: SupabaseClient
    private lateinit var requests: MutableList<RecordedRequest>
    private var renewals = 0

    @Test
    fun `GIVEN a report WHEN sending THEN posts it as JSON to the function`() = runTest {
        // Given
        prepareScenario(Answer(CREATED_BODY))

        // When
        dataSource.send(request)

        // Then
        val sent = requests.single()
        assertEquals(
            expected = HttpMethod.Post,
            actual = sent.method,
        )
        assertEquals(
            expected = "/functions/v1/report-ai-content",
            actual = sent.path,
        )
        assertEquals(
            expected = ContentType.Application.Json,
            actual = sent.contentType?.withoutParameters(),
        )
        assertEquals(
            expected = Json.parseToJsonElement(
                """{"source":"ai_chat","reference":"Genesis 1","reason":"other","comment":"Out of place",""" +
                    """"content":"The \"answer\"\nin two lines","language":"pt-BR"}""",
            ),
            actual = sent.body,
        )
    }

    @Test
    fun `GIVEN a report without a comment WHEN sending THEN the body has no comment`() = runTest {
        // Given
        prepareScenario(Answer(CREATED_BODY))

        // When
        dataSource.send(request.copy(comment = null))

        // Then
        val comment = requests.single().body["comment"]
        assertTrue(comment == null || comment == JsonNull)
    }

    @Test
    fun `GIVEN a text the account already reported WHEN sending THEN it is a success`() = runTest {
        // Given
        prepareScenario(Answer("""{"status":"already_reported"}"""))

        // When
        val result = runCatching { dataSource.send(request) }

        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `GIVEN an access token that ran out WHEN sending THEN renews the session and sends it again`() = runTest {
        // Given
        prepareScenario(unauthorized, Answer(CREATED_BODY))
        signIn()

        // When
        dataSource.send(request)

        // Then
        assertEquals(
            expected = 1,
            actual = renewals,
        )
        assertEquals(
            expected = 2,
            actual = requests.size,
        )
        assertEquals(
            expected = requests.first().body,
            actual = requests.last().body,
        )
    }

    @Test
    fun `GIVEN a renewed session refused too WHEN sending THEN fails with the 401 after one retry`() = runTest {
        // Given
        prepareScenario(unauthorized, unauthorized)
        signIn()

        // When
        val result = runCatching { dataSource.send(request) }

        // Then
        assertEquals(
            expected = 401,
            actual = assertIs<RestException>(result.exceptionOrNull()).statusCode,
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
    fun `GIVEN the daily limit reached WHEN sending THEN fails with the body of the server and no retry`() = runTest {
        // Given
        val body = """{"code":"REPORT_LIMIT_REACHED","daily_limit":10}"""
        prepareScenario(
            Answer(
                body = body,
                status = HttpStatusCode.TooManyRequests,
            ),
        )
        signIn()

        // When
        val result = runCatching { dataSource.send(request) }

        // Then
        val exception = assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = 429,
            actual = exception.statusCode,
        )
        assertEquals(
            expected = body,
            actual = exception.error,
        )
        assertEquals(
            expected = 1,
            actual = requests.size,
        )
    }

    @Test
    fun `GIVEN no network WHEN sending THEN fails as a request that reached no server`() = runTest {
        // Given
        prepareScenario(Answer(failure = IOException("Unable to resolve host")))

        // When
        val result = runCatching { dataSource.send(request) }

        // Then
        assertIs<HttpRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a server that answers too slowly WHEN sending THEN fails as a timeout`() = runTest {
        // Given
        prepareScenario(
            Answer(
                failure = HttpRequestTimeoutException(
                    url = "https://project.supabase.co/functions/v1/report-ai-content",
                    timeoutMillis = 10_000L,
                ),
            ),
        )

        // When
        val result = runCatching { dataSource.send(request) }

        // Then
        assertIs<HttpRequestTimeoutException>(result.exceptionOrNull())
    }

    private suspend fun signIn() {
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
    }

    private class Answer(
        val body: String = "",
        val status: HttpStatusCode = HttpStatusCode.OK,
        val failure: Throwable? = null,
    )

    private class RecordedRequest(
        val method: HttpMethod,
        val path: String,
        val contentType: ContentType?,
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
                                method = request.method,
                                path = request.url.encodedPath,
                                contentType = request.body.contentType,
                                body = Json
                                    .parseToJsonElement(request.body.toByteArray().decodeToString())
                                    .jsonObject,
                            )
                            answer.failure?.let { throw it }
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
        dataSource = AiContentReportRemoteDataSourceImpl(
            functions = client.functions,
            freshSessionRunner = createFreshSessionRunner(
                auth = client.auth,
                checkRemoteSessionState = {
                    renewals++
                    RemoteSessionState.ACTIVE
                },
            ),
            // The settings of the app's own Json (jsonReaderModule).
            json = Json { ignoreUnknownKeys = true },
        )
    }

    private companion object {
        const val CREATED_BODY = """{"status":"created"}"""
    }
}
