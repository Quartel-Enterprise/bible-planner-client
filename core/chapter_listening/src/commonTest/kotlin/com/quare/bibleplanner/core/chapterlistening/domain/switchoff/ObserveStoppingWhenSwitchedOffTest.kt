package com.quare.bibleplanner.core.chapterlistening.domain.switchoff

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveStoppingWhenSwitchedOffTest {
    private lateinit var isEnabledSource: MutableStateFlow<Boolean>
    private lateinit var isEnabled: SharedFlow<Boolean>
    private var stopCount = 0

    @Test
    fun `GIVEN a session while on WHEN switched off THEN stops it`() = runTest(UnconfinedTestDispatcher()) {
        // Given
        prepareScenario(
            isInitiallyEnabled = true,
            hasSession = true,
        )

        // When
        isEnabledSource.value = false

        // Then
        assertEquals(1, stopCount)
        assertEquals(listOf(false), isEnabled.replayCache)
    }

    @Test
    fun `GIVEN a session and off from the start WHEN observing THEN keeps it`() = runTest(UnconfinedTestDispatcher()) {
        // Given
        prepareScenario(
            isInitiallyEnabled = false,
            hasSession = true,
        )

        // When
        val replayed = isEnabled.replayCache

        // Then
        assertEquals(0, stopCount)
        assertEquals(listOf(false), replayed)
    }

    @Test
    fun `GIVEN no session while on WHEN switched off THEN stops nothing`() = runTest(UnconfinedTestDispatcher()) {
        // Given
        prepareScenario(
            isInitiallyEnabled = true,
            hasSession = false,
        )

        // When
        isEnabledSource.value = false

        // Then
        assertEquals(0, stopCount)
    }

    private fun TestScope.prepareScenario(
        isInitiallyEnabled: Boolean,
        hasSession: Boolean,
    ) {
        stopCount = 0
        isEnabledSource = MutableStateFlow(isInitiallyEnabled)
        isEnabled = isEnabledSource.observeStoppingWhenSwitchedOff(
            scope = backgroundScope,
            hasSession = { hasSession },
            stop = { stopCount++ },
        )
    }
}
