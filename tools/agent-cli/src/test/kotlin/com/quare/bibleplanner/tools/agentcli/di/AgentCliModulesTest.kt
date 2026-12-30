package com.quare.bibleplanner.tools.agentcli.di

import com.quare.bibleplanner.core.provider.appcheck.CachedAppCheckTokenProvider
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.tools.agentcli.log.SessionLog
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlinx.serialization.json.Json
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.TimeSource

internal class AgentCliModulesTest {
    private val appCheckVariables = mapOf(
        "APP_CHECK_WINDOWS_APP_ID" to "1:123:web:abc",
        "APP_CHECK_WINDOWS_API_KEY" to "fake-key",
        "APP_CHECK_DEBUG_TOKEN" to "fake-debug-token",
    )

    // Why: what the shared graph gives the provider in the app, which these modules are loaded over.
    private val sharedGraphStandIn = module {
        single { HttpClient(MockEngine { respondOk() }) }
        single<Json> { Json }
        single { ApplicationScope() }
    }

    @Test
    fun `GIVEN every App Check variable WHEN resolving the provider THEN it is the one that trades the debug token`() {
        // Given
        val variables = appCheckVariables

        // When
        val provider = resolveAppCheckTokenProviderOrNull(variables)

        // Then
        assertIs<CachedAppCheckTokenProvider>(provider)
    }

    @Test
    fun `GIVEN a blank App Check variable WHEN resolving the provider THEN the modules bind none`() {
        // Given
        val variables = appCheckVariables + ("APP_CHECK_WINDOWS_API_KEY" to " ")

        // When
        val provider = resolveAppCheckTokenProviderOrNull(variables)

        // Then
        assertNull(provider)
    }

    @Test
    fun `GIVEN no App Check variable WHEN resolving the provider THEN the modules bind none`() {
        // Given
        val variables = emptyMap<String, String>()

        // When
        val provider = resolveAppCheckTokenProviderOrNull(variables)

        // Then
        assertNull(provider)
    }

    private fun resolveAppCheckTokenProviderOrNull(variables: Map<String, String>): AppCheckTokenProvider? {
        val application = koinApplication {
            modules(
                sharedGraphStandIn + createAgentCliModules(
                    log = SessionLog(TimeSource.Monotonic),
                    readVariable = variables::get,
                ),
            )
        }
        return try {
            application.koin.getOrNull<AppCheckTokenProvider>()
        } finally {
            application.close()
        }
    }
}
