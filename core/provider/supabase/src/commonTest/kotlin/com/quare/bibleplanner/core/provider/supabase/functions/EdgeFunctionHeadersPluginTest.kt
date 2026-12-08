package com.quare.bibleplanner.core.provider.supabase.functions

import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.client.request.post
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EdgeFunctionHeadersPluginTest {
    private lateinit var sentRequests: MutableList<HttpRequestData>
    private var tokenRequests: Int = 0
    private lateinit var client: HttpClient

    @BeforeTest
    fun setUp() {
        sentRequests = mutableListOf()
        tokenRequests = 0
        val edgeFunctionHeaders = EdgeFunctionHeaders(
            appVersion = APP_VERSION,
            appPlatform = AppPlatform.IOS,
            appCheckTokenProvider = {
                tokenRequests++
                TOKEN
            },
            // Why: the fake answers at once, before runTest's clock could skip the App Check wait.
            applicationScope = ApplicationScope(CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)),
        )
        client = HttpClient(
            MockEngine { request ->
                sentRequests += request
                respondOk()
            },
        ) {
            install(createEdgeFunctionHeadersPlugin(edgeFunctionHeaders))
        }
    }

    @AfterTest
    fun tearDown() {
        client.close()
    }

    @Test
    fun `GIVEN the plugin installed WHEN invoking an edge function THEN the engine gets the three headers`() = runTest {
        // When
        client.post("$SUPABASE_URL/functions/v1/episodes")

        // Then
        val headers = sentRequests.single().headers
        assertEquals(TOKEN, headers[APP_CHECK_HEADER])
        assertEquals(APP_VERSION, headers[APP_VERSION_HEADER])
        assertEquals("ios", headers[APP_PLATFORM_HEADER])
    }

    @Test
    fun `GIVEN the plugin installed WHEN querying the database THEN the engine gets none of the headers`() = runTest {
        // When
        client.get("$SUPABASE_URL/rest/v1/plans")

        // Then
        val headers = sentRequests.single().headers
        assertNull(headers[APP_CHECK_HEADER])
        assertNull(headers[APP_VERSION_HEADER])
        assertNull(headers[APP_PLATFORM_HEADER])
        assertEquals(0, tokenRequests)
    }

    private companion object {
        const val SUPABASE_URL = "https://project.supabase.co"
        const val APP_VERSION = "2.16.0"
        const val TOKEN = "app-check-token"
        const val APP_CHECK_HEADER = "x-firebase-appcheck"
        const val APP_VERSION_HEADER = "x-app-version"
        const val APP_PLATFORM_HEADER = "x-app-platform"
    }
}
