package com.quare.bibleplanner.core.provider.supabase.functions

import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.url
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class EdgeFunctionHeadersTest {
    private val appCheckTimeout: Duration = 3.seconds
    private val tokenWithinTimeoutDelay: Duration = 2.seconds
    private val uncancellableTokenDelay: Duration = 20.seconds
    private lateinit var tokenProvider: FakeAppCheckTokenProvider
    private lateinit var edgeFunctionHeaders: EdgeFunctionHeaders

    @Test
    fun `GIVEN a token WHEN calling an edge function THEN sends the App Check token`() = runTest {
        // Given
        prepareScenario()
        val request = functionRequest()

        // When
        edgeFunctionHeaders.applyTo(request)

        // Then
        assertEquals(
            expected = listOf(TOKEN),
            actual = request.headers.getAll(APP_CHECK_HEADER),
        )
    }

    @Test
    fun `GIVEN the app version WHEN calling an edge function THEN sends the app version`() = runTest {
        // Given
        prepareScenario()
        val request = functionRequest()

        // When
        edgeFunctionHeaders.applyTo(request)

        // Then
        assertEquals(
            expected = listOf(APP_VERSION),
            actual = request.headers.getAll(APP_VERSION_HEADER),
        )
    }

    @Test
    fun `GIVEN the Mac app WHEN calling an edge function THEN sends the macos platform`() = runTest {
        // Given
        prepareScenario(appPlatform = AppPlatform.MACOS)
        val request = functionRequest()

        // When
        edgeFunctionHeaders.applyTo(request)

        // Then
        assertEquals(
            expected = listOf("macos"),
            actual = request.headers.getAll(APP_PLATFORM_HEADER),
        )
    }

    @Test
    fun `GIVEN no token WHEN calling an edge function THEN sends the version and platform without App Check`() =
        runTest {
            // Given
            prepareScenario(getToken = { null })
            val request = functionRequest()

            // When
            edgeFunctionHeaders.applyTo(request)

            // Then
            assertNull(request.headers[APP_CHECK_HEADER])
            assertEquals(APP_VERSION, request.headers[APP_VERSION_HEADER])
            assertEquals("android", request.headers[APP_PLATFORM_HEADER])
        }

    @Test
    fun `GIVEN the token provider fails WHEN calling an edge function THEN sends the request without App Check`() =
        runTest {
            // Given
            prepareScenario(getToken = { error("attestation failed") })
            val request = functionRequest()

            // When
            edgeFunctionHeaders.applyTo(request)

            // Then
            assertNull(request.headers[APP_CHECK_HEADER])
            assertEquals(APP_VERSION, request.headers[APP_VERSION_HEADER])
            assertEquals("android", request.headers[APP_PLATFORM_HEADER])
        }

    @Test
    fun `GIVEN the token provider hangs WHEN calling an edge function THEN gives up on App Check after the timeout`() =
        runTest {
            // Given
            prepareScenario(getToken = { awaitCancellation() })
            val request = functionRequest()

            // When
            edgeFunctionHeaders.applyTo(request)

            // Then
            assertNull(request.headers[APP_CHECK_HEADER])
            assertEquals(APP_VERSION, request.headers[APP_VERSION_HEADER])
            assertEquals(appCheckTimeout.inWholeMilliseconds, currentTime)
        }

    @Test
    fun `GIVEN a provider that ignores cancellation WHEN calling an edge function THEN stops waiting on time`() =
        runTest {
            // Given
            prepareScenario(
                getToken = {
                    withContext(NonCancellable) { delay(uncancellableTokenDelay) }
                    TOKEN
                },
            )
            val request = functionRequest()

            // When
            edgeFunctionHeaders.applyTo(request)

            // Then
            assertNull(request.headers[APP_CHECK_HEADER])
            assertEquals(appCheckTimeout.inWholeMilliseconds, currentTime)
        }

    @Test
    fun `GIVEN a slow token within the timeout WHEN calling an edge function THEN still sends the token`() = runTest {
        // Given
        prepareScenario(
            getToken = {
                delay(tokenWithinTimeoutDelay)
                TOKEN
            },
        )
        val request = functionRequest()

        // When
        edgeFunctionHeaders.applyTo(request)

        // Then
        assertEquals(
            expected = listOf(TOKEN),
            actual = request.headers.getAll(APP_CHECK_HEADER),
        )
    }

    @Test
    fun `GIVEN a caller App Check header WHEN calling an edge function THEN keeps it without asking for a token`() =
        runTest {
            // Given
            prepareScenario()
            val request = functionRequest().apply {
                headers.append("X-Firebase-AppCheck", CALLER_TOKEN)
            }

            // When
            edgeFunctionHeaders.applyTo(request)

            // Then
            assertEquals(
                expected = listOf(CALLER_TOKEN),
                actual = request.headers.getAll(APP_CHECK_HEADER),
            )
            assertEquals(0, tokenProvider.calls)
        }

    @Test
    fun `GIVEN the caller already asked for a token in vain WHEN calling an edge function THEN does not ask again`() =
        runTest {
            // Given
            prepareScenario()
            val request = functionRequest().apply {
                attributes.put(AppCheckFetchedByCaller, Unit)
            }

            // When
            edgeFunctionHeaders.applyTo(request)

            // Then
            assertNull(request.headers[APP_CHECK_HEADER])
            assertEquals(APP_VERSION, request.headers[APP_VERSION_HEADER])
            assertEquals(0, tokenProvider.calls)
        }

    @Test
    fun `GIVEN the caller set the version and platform WHEN calling an edge function THEN does not duplicate them`() =
        runTest {
            // Given
            prepareScenario()
            val request = functionRequest().apply {
                headers.append("X-App-Version", CALLER_VERSION)
                headers.append("X-App-Platform", "web")
            }

            // When
            edgeFunctionHeaders.applyTo(request)

            // Then
            assertEquals(
                expected = listOf(CALLER_VERSION),
                actual = request.headers.getAll(APP_VERSION_HEADER),
            )
            assertEquals(
                expected = listOf("web"),
                actual = request.headers.getAll(APP_PLATFORM_HEADER),
            )
        }

    @Test
    fun `GIVEN requests to other Supabase services WHEN sending them THEN adds no header and asks for no token`() =
        runTest {
            // Given
            prepareScenario()
            val requests = listOf(
                "$SUPABASE_URL/auth/v1/token",
                "$SUPABASE_URL/rest/v1/plans",
                "$SUPABASE_URL/storage/v1/object/bibles/nvi.json",
                "$SUPABASE_URL/realtime/v1/websocket",
            ).map(::requestTo)

            // When
            requests.forEach { request -> edgeFunctionHeaders.applyTo(request) }

            // Then
            requests.forEach { request ->
                assertNull(request.headers[APP_CHECK_HEADER])
                assertNull(request.headers[APP_VERSION_HEADER])
                assertNull(request.headers[APP_PLATFORM_HEADER])
            }
            assertEquals(0, tokenProvider.calls)
        }

    private fun functionRequest(): HttpRequestBuilder = requestTo("$SUPABASE_URL/functions/v1/episodes")

    private fun requestTo(urlString: String): HttpRequestBuilder = HttpRequestBuilder().apply { url(urlString) }

    private fun TestScope.prepareScenario(
        getToken: suspend () -> String? = { TOKEN },
        appPlatform: AppPlatform = AppPlatform.ANDROID,
    ) {
        tokenProvider = FakeAppCheckTokenProvider(getToken = getToken)
        edgeFunctionHeaders = EdgeFunctionHeaders(
            appVersion = APP_VERSION,
            appPlatform = appPlatform,
            appCheckTokenProvider = tokenProvider,
            // Why: the fetch runs on the test's clock, apart from the test, as it does apart from the call in the app.
            applicationScope = ApplicationScope(
                CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler)),
            ),
        )
    }

    private companion object {
        const val SUPABASE_URL = "https://project.supabase.co"
        const val APP_VERSION = "2.16.0"
        const val CALLER_VERSION = "1.0.0"
        const val TOKEN = "app-check-token"
        const val CALLER_TOKEN = "caller-token"
        const val APP_CHECK_HEADER = "x-firebase-appcheck"
        const val APP_VERSION_HEADER = "x-app-version"
        const val APP_PLATFORM_HEADER = "x-app-platform"
    }
}

private class FakeAppCheckTokenProvider(
    private val getToken: suspend () -> String?,
) : AppCheckTokenProvider {
    var calls: Int = 0
        private set

    override suspend fun getToken(): String? {
        calls++
        return getToken.invoke()
    }
}
