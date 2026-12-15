package com.quare.bibleplanner.core.presentation.flow

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EmitWhenSubscribedTest {
    @Test
    fun `GIVEN no subscriber yet WHEN emitting once subscribed THEN the first subscriber receives it`() = runTest {
        // Given
        val flow = MutableSharedFlow<String>()
        val received = mutableListOf<String>()
        backgroundScope.launch { flow.emitWhenSubscribed("value") }
        runCurrent()

        // When
        backgroundScope.launch { flow.collect { value -> received += value } }
        runCurrent()

        // Then
        assertEquals(listOf("value"), received)
    }
}
