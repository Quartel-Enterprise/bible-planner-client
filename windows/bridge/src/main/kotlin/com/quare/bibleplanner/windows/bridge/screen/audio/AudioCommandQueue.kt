package com.quare.bibleplanner.windows.bridge.screen.audio

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

// Why: the player and the media controls speak to the same screen, and what they say before it opens waits for it.
internal class AudioCommandQueue {
    // Why: bounded, since nobody takes them when the app couldn't open the screen, and one is told every second.
    private val channel = Channel<AudioCommand>(
        capacity = CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    val commands: Flow<AudioCommand> = channel.receiveAsFlow()

    fun send(command: AudioCommand) {
        channel.trySend(command)
    }

    private companion object {
        const val CAPACITY = 64
    }
}
