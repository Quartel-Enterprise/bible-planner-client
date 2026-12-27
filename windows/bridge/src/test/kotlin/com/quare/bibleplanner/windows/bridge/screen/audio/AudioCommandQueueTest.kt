package com.quare.bibleplanner.windows.bridge.screen.audio

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class AudioCommandQueueTest {
    private val queue = AudioCommandQueue()

    @Test
    fun `GIVEN commands sent before anyone listens WHEN listening THEN gets them all in order`() = runTest {
        // Given
        val sent = List(64) { index -> AudioCommand.Pause(take = index) }
        sent.forEach(queue::send)

        // When
        val received = queue.commands.take(sent.size).toList()

        // Then
        assertEquals<List<AudioCommand>>(sent, received)
    }

    @Test
    fun `GIVEN a thousand commands nobody took WHEN listening THEN only the last ones waited`() = runTest {
        // Given
        val sent = List(1000) { index -> AudioCommand.Pause(take = index) }
        sent.forEach(queue::send)

        // When
        val received = queue.commands.take(64).toList()

        // Then
        assertEquals<List<AudioCommand>>(sent.takeLast(64), received)
    }

    @Test
    fun `GIVEN someone listening WHEN sending more commands THEN they follow the ones that waited`() = runTest {
        // Given
        val received = mutableListOf<AudioCommand>()
        queue.send(AudioCommand.Pause(take = 1))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { queue.commands.toList(received) }

        // When
        queue.send(AudioCommand.Release)
        queue.send(AudioCommand.Hide)

        // Then
        assertEquals(
            listOf(
                AudioCommand.Pause(take = 1),
                AudioCommand.Release,
                AudioCommand.Hide,
            ),
            received,
        )
    }
}
