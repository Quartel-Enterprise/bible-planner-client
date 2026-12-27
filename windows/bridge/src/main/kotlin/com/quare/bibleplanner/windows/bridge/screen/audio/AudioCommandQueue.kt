package com.quare.bibleplanner.windows.bridge.screen.audio

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

// Why: the player and the media controls speak to the same screen, and what they say before it opens waits for it.
internal class AudioCommandQueue {
    private val channel = Channel<AudioCommand>(Channel.UNLIMITED)

    val commands: Flow<AudioCommand> = channel.receiveAsFlow()

    fun send(command: AudioCommand) {
        channel.trySend(command)
    }
}
