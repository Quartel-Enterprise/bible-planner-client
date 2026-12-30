package com.quare.bibleplanner.tools.agentcli.di

import com.quare.bibleplanner.tools.agentcli.log.SessionLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TimeSource

internal class AgentCliModulesTest {
    private val appCheckVariables = mapOf(
        "APP_CHECK_WINDOWS_APP_ID" to "1:123:web:abc",
        "APP_CHECK_WINDOWS_API_KEY" to "fake-key",
        "APP_CHECK_DEBUG_TOKEN" to "fake-debug-token",
    )

    @Test
    fun `GIVEN every App Check variable WHEN creating the modules THEN adds the one that trades the debug token`() {
        // Given
        val withoutVariables = countModules(emptyMap())

        // When
        val withVariables = countModules(appCheckVariables)

        // Then
        assertEquals(withoutVariables + 1, withVariables)
    }

    @Test
    fun `GIVEN a blank App Check variable WHEN creating the modules THEN sends no token as without them`() {
        // Given
        val withoutVariables = countModules(emptyMap())

        // When
        val withBlankKey = countModules(appCheckVariables + ("APP_CHECK_WINDOWS_API_KEY" to " "))

        // Then
        assertEquals(withoutVariables, withBlankKey)
    }

    private fun countModules(variables: Map<String, String>): Int = createAgentCliModules(
        log = SessionLog(TimeSource.Monotonic),
        readVariable = variables::get,
    ).size
}
