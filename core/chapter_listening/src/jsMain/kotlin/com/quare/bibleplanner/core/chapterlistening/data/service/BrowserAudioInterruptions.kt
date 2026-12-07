package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

// Why: the audio element learns that the browser refused to play, but the controller hears it from the session.
internal class BrowserAudioInterruptions {
    private val channel = Channel<AudioInterruptionModel>(Channel.UNLIMITED)
    val interruptions: Flow<AudioInterruptionModel> = channel.receiveAsFlow()

    fun interrupt(interruption: AudioInterruptionModel) {
        channel.trySend(interruption)
    }
}
