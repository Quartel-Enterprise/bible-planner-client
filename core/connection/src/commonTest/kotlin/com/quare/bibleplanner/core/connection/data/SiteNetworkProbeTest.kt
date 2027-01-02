package com.quare.bibleplanner.core.connection.data

import com.quare.bibleplanner.core.connection.domain.model.NetworkProbeResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpResponseData
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

internal class SiteNetworkProbeTest {
    private val timeSource = TestTimeSource()
    private lateinit var probe: SiteNetworkProbe

    @Test
    fun `GIVEN a site that answers at once WHEN probing THEN the network is good`() = runTest {
        // Given
        prepareScenario { respond(content = "") }

        // When
        val result = probe()

        // Then
        assertEquals(NetworkProbeResult.GOOD, result)
    }

    @Test
    fun `GIVEN a site that takes seconds WHEN probing THEN the network is slow`() = runTest {
        // Given
        prepareScenario {
            timeSource += 3.seconds
            respond(content = "")
        }

        // When
        val result = probe()

        // Then
        assertEquals(NetworkProbeResult.SLOW, result)
    }

    @Test
    fun `GIVEN a site out of reach WHEN probing THEN the network is unreachable`() = runTest {
        // Given
        prepareScenario { throw IOException("No route to host") }

        // When
        val result = probe()

        // Then
        assertEquals(NetworkProbeResult.UNREACHABLE, result)
    }

    private fun prepareScenario(answer: suspend MockRequestHandleScope.() -> HttpResponseData) {
        probe = SiteNetworkProbe(
            httpClient = HttpClient(MockEngine { answer() }) { install(HttpTimeout) },
            timeSource = timeSource,
        )
    }
}
