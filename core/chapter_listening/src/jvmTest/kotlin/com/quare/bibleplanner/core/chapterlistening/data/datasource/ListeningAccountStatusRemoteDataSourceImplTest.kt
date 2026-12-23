package com.quare.bibleplanner.core.chapterlistening.data.datasource

import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusRequestDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountUnlockDto
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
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
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class ListeningAccountStatusRemoteDataSourceImplTest {
    private val request = ListeningAccountStatusRequestDto(utcOffsetMinutes = -180)
    private lateinit var dataSource: ListeningAccountStatusRemoteDataSourceImpl
    private lateinit var requestedPaths: MutableList<String>
    private lateinit var requestBodies: MutableList<String>
    private lateinit var authorizations: MutableList<String?>

    @Test
    fun `GIVEN a device offset WHEN asking for the status THEN sends it to the status function`() = runTest {
        // Given
        prepareScenario(respond = { respondJson(STATUS) })

        // When
        dataSource.fetchStatus(request)

        // Then
        assertEquals(listOf("/functions/v1/get-chapter-listening-status"), requestedPaths)
        assertEquals(listOf("""{"utc_offset_minutes":-180}"""), requestBodies)
        assertEquals(listOf<String?>("Bearer access-token"), authorizations)
    }

    @Test
    fun `GIVEN an answer with fields this version ignores WHEN asking for the status THEN reads the day`() = runTest {
        // Given
        prepareScenario(respond = { respondJson(STATUS) })

        // When
        val status = dataSource.fetchStatus(request)

        // Then
        assertEquals(
            ListeningAccountStatusDto(
                isUnlimited = false,
                freeDailyLimit = 1,
                freeRemainingToday = 0,
                rewardedDailyLimit = 3,
                rewardedRemainingToday = 2,
                unlockedChapters = listOf(
                    ListeningAccountUnlockDto(
                        book = "GENESIS",
                        chapter = 1,
                        source = "free",
                    ),
                    ListeningAccountUnlockDto(
                        book = "JOHN",
                        chapter = 3,
                        source = "rewarded",
                    ),
                ),
            ),
            status,
        )
    }

    @Test
    fun `GIVEN a server without the status function WHEN asking for the status THEN fails with its 404`() = runTest {
        // Given
        prepareScenario(
            respond = {
                respondJson(
                    body = """{"code":"NOT_FOUND"}""",
                    status = HttpStatusCode.NotFound,
                )
            },
        )

        // When
        val result = runCatching { dataSource.fetchStatus(request) }

        // Then
        assertEquals(404, assertIs<RestException>(result.exceptionOrNull()).statusCode)
    }

    @Test
    fun `GIVEN an expired access token WHEN asking for the status THEN renews the session and asks again`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.headers[HttpHeaders.Authorization] == "Bearer renewed-token") {
                    respondJson(STATUS)
                } else {
                    respondJson(
                        body = """{"error":"Unauthorized"}""",
                        status = HttpStatusCode.Unauthorized,
                    )
                }
            },
        )

        // When
        val status = dataSource.fetchStatus(request)

        // Then
        assertEquals(2, status.rewardedRemainingToday)
        assertEquals(listOf<String?>("Bearer access-token", "Bearer renewed-token"), authorizations)
    }

    private fun MockRequestHandleScope.respondJson(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): HttpResponseData = respond(
        content = body,
        status = status,
        headers = headersOf(
            name = HttpHeaders.ContentType,
            value = "application/json",
        ),
    )

    private suspend fun Auth.signIn(accessToken: String) {
        importSession(
            session = UserSession(
                accessToken = accessToken,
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

    private suspend fun prepareScenario(respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) {
        requestedPaths = mutableListOf()
        requestBodies = mutableListOf()
        authorizations = mutableListOf()
        val client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine(
                MockEngineConfig().apply {
                    dispatcher = Dispatchers.Unconfined
                    reuseHandlers = true
                    addHandler { request ->
                        requestedPaths += request.url.encodedPath
                        requestBodies += request.body.toByteArray().decodeToString()
                        authorizations += request.headers[HttpHeaders.Authorization]
                        respond(request)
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
        // Auth loads its (empty) stored session in the background, which would clear an imported one.
        client.auth.awaitInitialization()
        client.auth.signIn("access-token")
        dataSource = ListeningAccountStatusRemoteDataSourceImpl(
            functions = client.functions,
            json = Json { ignoreUnknownKeys = true },
            freshSessionRunner = FreshSessionRunner(
                auth = client.auth,
                checkRemoteSessionState = {
                    client.auth.signIn("renewed-token")
                    RemoteSessionState.ACTIVE
                },
                currentTimestampProvider = { 0L },
            ),
        )
    }

    private companion object {
        const val STATUS =
            """{"is_unlimited":false,"free_daily_limit":1,"free_remaining_today":0,"rewarded_daily_limit":3,""" +
                """"rewarded_remaining_today":2,"unlocked_chapters":[""" +
                """{"book":"GENESIS","chapter":1,"source":"free","unlocked_at":"2026-12-23T12:00:00Z"},""" +
                """{"book":"JOHN","chapter":3,"source":"rewarded"}],"resets_at":"2026-12-24T03:00:00Z"}"""
    }
}
