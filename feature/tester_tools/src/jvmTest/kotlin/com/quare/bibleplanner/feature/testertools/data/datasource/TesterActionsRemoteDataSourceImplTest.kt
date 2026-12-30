package com.quare.bibleplanner.feature.testertools.data.datasource

import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsRequestDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsResponseDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterQuotaUsageDto
import com.quare.bibleplanner.feature.testertools.data.mapper.TesterActionsMapper
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionFailure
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
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class TesterActionsRemoteDataSourceImplTest {
    private lateinit var dataSource: TesterActionsRemoteDataSourceImpl
    private lateinit var requests: MutableList<RecordedRequest>
    private val unauthorizedBody = """{"error":"Invalid JWT"}"""
    private var renewals = 0

    @Test
    fun `GIVEN a test account WHEN asking for the status THEN posts it with no allowance to tester-actions`() =
        runTest {
            // Given
            prepareScenario(
                body = """{"is_pro":false,"quotas":[]}""",
                status = HttpStatusCode.OK,
            )

            // When
            dataSource.run(
                TesterActionsRequestDto(
                    action = "status",
                    quota = null,
                    utcOffsetMinutes = -180,
                ),
            )

            // Then
            val request = requests.single()
            assertEquals(
                expected = "POST",
                actual = request.method,
            )
            assertEquals(
                expected = "/functions/v1/tester-actions",
                actual = request.path,
            )
            assertEquals(
                expected = Json.parseToJsonElement("""{"action":"status","quota":null,"utc_offset_minutes":-180}"""),
                actual = request.body,
            )
        }

    @Test
    fun `GIVEN a test account WHEN asking to spend an allowance THEN posts its name and the offset`() = runTest {
        // Given
        prepareScenario(
            body = """{"is_pro":false,"quotas":[]}""",
            status = HttpStatusCode.OK,
        )

        // When
        dataSource.run(
            TesterActionsRequestDto(
                action = "exhaust",
                quota = "chapter_listening",
                utcOffsetMinutes = 330,
            ),
        )

        // Then
        assertEquals(
            expected = Json.parseToJsonElement(
                """{"action":"exhaust","quota":"chapter_listening","utc_offset_minutes":330}""",
            ),
            actual = requests.single().body,
        )
    }

    @Test
    fun `GIVEN the server answers the allowances WHEN running an action THEN reads each with its use and limit`() =
        runTest {
            // Given
            prepareScenario(
                body = """{"is_pro":false,"quotas":[{"quota":"day_study","used":1,"limit":3},""" +
                    """{"quota":"chat","used":10,"limit":10},{"quota":"rewarded_study","used":0,"limit":0}]}""",
                status = HttpStatusCode.OK,
            )

            // When
            val response = dataSource.run(
                TesterActionsRequestDto(
                    action = "reset",
                    quota = "all",
                    utcOffsetMinutes = 0,
                ),
            )

            // Then
            assertEquals(
                expected = TesterActionsResponseDto(
                    isPro = false,
                    quotas = listOf(
                        TesterQuotaUsageDto(
                            quota = "day_study",
                            used = 1,
                            limit = 3,
                        ),
                        TesterQuotaUsageDto(
                            quota = "chat",
                            used = 10,
                            limit = 10,
                        ),
                        TesterQuotaUsageDto(
                            quota = "rewarded_study",
                            used = 0,
                            limit = 0,
                        ),
                    ),
                ),
                actual = response,
            )
        }

    @Test
    fun `GIVEN the server answers a Pro account WHEN running an action THEN reads it as Pro with its allowances`() =
        runTest {
            // Given
            prepareScenario(
                body = """{"is_pro":true,"quotas":[{"quota":"chat","used":4,"limit":10}]}""",
                status = HttpStatusCode.OK,
            )

            // When
            val response = dataSource.run(
                TesterActionsRequestDto(
                    action = "status",
                    quota = null,
                    utcOffsetMinutes = 0,
                ),
            )

            // Then
            assertEquals(
                expected = TesterActionsResponseDto(
                    isPro = true,
                    quotas = listOf(
                        TesterQuotaUsageDto(
                            quota = "chat",
                            used = 4,
                            limit = 10,
                        ),
                    ),
                ),
                actual = response,
            )
        }

    @Test
    fun `GIVEN an access token that ran out on a Pro account WHEN running an action THEN reads the second answer`() =
        runTest {
            // Given
            prepareScenario(
                body = unauthorizedBody,
                status = HttpStatusCode.Unauthorized,
                bodyAfterRenewal = """{"is_pro":true,"quotas":[]}""",
                statusAfterRenewal = HttpStatusCode.OK,
            )

            // When
            val response = dataSource.run(
                TesterActionsRequestDto(
                    action = "status",
                    quota = null,
                    utcOffsetMinutes = 0,
                ),
            )

            // Then
            assertEquals(
                expected = TesterActionsResponseDto(
                    isPro = true,
                    quotas = emptyList(),
                ),
                actual = response,
            )
        }

    @Test
    fun `GIVEN a newer server that answers more fields WHEN running an action THEN still reads the allowances`() =
        runTest {
            // Given
            prepareScenario(
                body = """{"account":"free","is_pro":false,"quotas":[{"quota":"chat","used":2,"limit":10,""" +
                    """"resets_at":"2026-12-31"}]}""",
                status = HttpStatusCode.OK,
            )

            // When
            val response = dataSource.run(
                TesterActionsRequestDto(
                    action = "status",
                    quota = null,
                    utcOffsetMinutes = 0,
                ),
            )

            // Then
            assertEquals(
                expected = TesterActionsResponseDto(
                    isPro = false,
                    quotas = listOf(
                        TesterQuotaUsageDto(
                            quota = "chat",
                            used = 2,
                            limit = 10,
                        ),
                    ),
                ),
                actual = response,
            )
        }

    @Test
    fun `GIVEN an account that is not a test one WHEN running an action THEN fails as the mapper reads it`() = runTest {
        // Given
        prepareScenario(
            body = """{"code":"NOT_A_TEST_ACCOUNT"}""",
            status = HttpStatusCode.Forbidden,
        )

        // When
        val result = runCatching {
            dataSource.run(
                TesterActionsRequestDto(
                    action = "reset",
                    quota = "chat",
                    utcOffsetMinutes = 0,
                ),
            )
        }

        // Then
        val exception = assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = 403,
            actual = exception.statusCode,
        )
        assertEquals(
            expected = TesterActionFailure.NOT_A_TEST_ACCOUNT,
            actual = TesterActionsMapper().toFailure(exception),
        )
    }

    @Test
    fun `GIVEN an account that is not a test one WHEN running an action THEN asks once and renews no session`() =
        runTest {
            // Given
            prepareScenario(
                body = """{"code":"NOT_A_TEST_ACCOUNT"}""",
                status = HttpStatusCode.Forbidden,
            )

            // When
            val result = runCatching {
                dataSource.run(
                    TesterActionsRequestDto(
                        action = "reset",
                        quota = "chat",
                        utcOffsetMinutes = 0,
                    ),
                )
            }

            // Then
            assertTrue(result.isFailure)
            assertEquals(
                expected = 1,
                actual = requests.size,
            )
            assertEquals(
                expected = 0,
                actual = renewals,
            )
        }

    @Test
    fun `GIVEN a server that fails WHEN running an action THEN fails with the status of the function`() = runTest {
        // Given
        prepareScenario(
            body = "Internal Server Error",
            status = HttpStatusCode.InternalServerError,
        )

        // When
        val result = runCatching {
            dataSource.run(
                TesterActionsRequestDto(
                    action = "status",
                    quota = null,
                    utcOffsetMinutes = 0,
                ),
            )
        }

        // Then
        val exception = assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = 500,
            actual = exception.statusCode,
        )
    }

    @Test
    fun `GIVEN a server that fails WHEN running an action THEN asks once and renews no session`() = runTest {
        // Given
        prepareScenario(
            body = "Internal Server Error",
            status = HttpStatusCode.InternalServerError,
        )

        // When
        val result = runCatching {
            dataSource.run(
                TesterActionsRequestDto(
                    action = "status",
                    quota = null,
                    utcOffsetMinutes = 0,
                ),
            )
        }

        // Then
        assertTrue(result.isFailure)
        assertEquals(
            expected = 1,
            actual = requests.size,
        )
        assertEquals(
            expected = 0,
            actual = renewals,
        )
    }

    @Test
    fun `GIVEN a server that answers the allowances WHEN running an action THEN asks once and renews no session`() =
        runTest {
            // Given
            prepareScenario(
                body = """{"is_pro":false,"quotas":[]}""",
                status = HttpStatusCode.OK,
            )

            // When
            dataSource.run(
                TesterActionsRequestDto(
                    action = "status",
                    quota = null,
                    utcOffsetMinutes = 0,
                ),
            )

            // Then
            assertEquals(
                expected = 1,
                actual = requests.size,
            )
            assertEquals(
                expected = 0,
                actual = renewals,
            )
        }

    @Test
    fun `GIVEN an access token that ran out WHEN running an action THEN renews the session and asks again`() = runTest {
        // Given
        prepareScenario(
            body = unauthorizedBody,
            status = HttpStatusCode.Unauthorized,
            bodyAfterRenewal = """{"is_pro":false,"quotas":[{"quota":"chat","used":0,"limit":10}]}""",
            statusAfterRenewal = HttpStatusCode.OK,
        )

        // When
        dataSource.run(
            TesterActionsRequestDto(
                action = "reset",
                quota = "chat",
                utcOffsetMinutes = -180,
            ),
        )

        // Then
        assertEquals(
            expected = 1,
            actual = renewals,
        )
        assertEquals(
            expected = List(2) {
                Json.parseToJsonElement("""{"action":"reset","quota":"chat","utc_offset_minutes":-180}""")
            },
            actual = requests.map { request -> request.body },
        )
    }

    @Test
    fun `GIVEN an access token that ran out WHEN running an action THEN answers what the second call got`() = runTest {
        // Given
        prepareScenario(
            body = unauthorizedBody,
            status = HttpStatusCode.Unauthorized,
            bodyAfterRenewal = """{"is_pro":false,"quotas":[{"quota":"chat","used":0,"limit":10}]}""",
            statusAfterRenewal = HttpStatusCode.OK,
        )

        // When
        val response = dataSource.run(
            TesterActionsRequestDto(
                action = "reset",
                quota = "chat",
                utcOffsetMinutes = 0,
            ),
        )

        // Then
        assertEquals(
            expected = TesterActionsResponseDto(
                isPro = false,
                quotas = listOf(
                    TesterQuotaUsageDto(
                        quota = "chat",
                        used = 0,
                        limit = 10,
                    ),
                ),
            ),
            actual = response,
        )
    }

    @Test
    fun `GIVEN a renewed session refused too WHEN running an action THEN fails as unauthorized after one retry`() =
        runTest {
            // Given
            prepareScenario(
                body = unauthorizedBody,
                status = HttpStatusCode.Unauthorized,
            )

            // When
            val result = runCatching {
                dataSource.run(
                    TesterActionsRequestDto(
                        action = "status",
                        quota = null,
                        utcOffsetMinutes = 0,
                    ),
                )
            }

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
    fun `GIVEN a renewed session that is not of a test account WHEN running an action THEN fails as the second call`() =
        runTest {
            // Given
            prepareScenario(
                body = unauthorizedBody,
                status = HttpStatusCode.Unauthorized,
                bodyAfterRenewal = """{"code":"NOT_A_TEST_ACCOUNT"}""",
                statusAfterRenewal = HttpStatusCode.Forbidden,
            )

            // When
            val result = runCatching {
                dataSource.run(
                    TesterActionsRequestDto(
                        action = "status",
                        quota = null,
                        utcOffsetMinutes = 0,
                    ),
                )
            }

            // Then
            assertEquals(
                expected = 403,
                actual = assertIs<RestException>(result.exceptionOrNull()).statusCode,
            )
            assertEquals(
                expected = 2,
                actual = requests.size,
            )
        }

    private class RecordedRequest(
        val method: String,
        val path: String,
        val body: JsonElement,
    )

    // The account is signed in, as on the screen: without a session a refused call has nothing to renew.
    private suspend fun prepareScenario(
        body: String,
        status: HttpStatusCode,
        bodyAfterRenewal: String = body,
        statusAfterRenewal: HttpStatusCode = status,
    ) {
        requests = mutableListOf()
        val recorded = requests
        val answers = listOf(body to status, bodyAfterRenewal to statusAfterRenewal)
        val client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine(
                MockEngineConfig().apply {
                    dispatcher = Dispatchers.Unconfined
                    answers.forEach { (answerBody, answerStatus) ->
                        addHandler { request ->
                            recorded += RecordedRequest(
                                method = request.method.value,
                                path = request.url.encodedPath,
                                body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()),
                            )
                            respond(
                                content = answerBody,
                                status = answerStatus,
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
        dataSource = TesterActionsRemoteDataSourceImpl(
            functions = client.functions,
            // The clock stays at zero: no session looks about to expire, and only a refused call renews it.
            freshSessionRunner = FreshSessionRunner(
                auth = client.auth,
                checkRemoteSessionState = {
                    renewals++
                    RemoteSessionState.ACTIVE
                },
                currentTimestampProvider = { 0L },
            ),
            // The settings of the app's own Json (jsonReaderModule).
            json = Json { ignoreUnknownKeys = true },
        )
    }
}
