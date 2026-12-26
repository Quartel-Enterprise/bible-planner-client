package com.quare.bibleplanner.windows.bridge.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ClosingSavesTest {
    @Test
    fun `GIVEN a screen that closed earlier and still saves WHEN joining THEN waits for its save`() = runTest {
        // Given
        val save = CompletableDeferred<Unit>()
        val closingSaves = ClosingSaves(backgroundScope)
        closingSaves.track { backgroundScope.launch { save.await() } }
        closingSaves.track {}

        // When
        val join = launch { closingSaves.joinAll() }
        runCurrent()

        // Then
        assertFalse(join.isCompleted)
        save.complete(Unit)
        runCurrent()
        assertTrue(join.isCompleted)
    }

    @Test
    fun `GIVEN work no closing screen started WHEN joining THEN does not wait for it`() = runTest {
        // Given
        val closingSaves = ClosingSaves(backgroundScope)
        backgroundScope.launch { awaitCancellation() }
        closingSaves.track {}

        // When
        val join = launch { closingSaves.joinAll() }
        runCurrent()

        // Then
        assertTrue(join.isCompleted)
    }

    @Test
    fun `GIVEN a screen that fails after it started a save WHEN joining THEN still waits for the save`() = runTest {
        // Given
        val save = CompletableDeferred<Unit>()
        val closingSaves = ClosingSaves(backgroundScope)
        runCatching {
            closingSaves.track {
                backgroundScope.launch { save.await() }
                error("boom")
            }
        }

        // When
        val join = launch { closingSaves.joinAll() }
        runCurrent()

        // Then
        assertFalse(join.isCompleted)
        save.complete(Unit)
    }
}
