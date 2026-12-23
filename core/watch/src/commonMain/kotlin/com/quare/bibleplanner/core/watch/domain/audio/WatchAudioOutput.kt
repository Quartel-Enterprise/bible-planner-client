package com.quare.bibleplanner.core.watch.domain.audio

import kotlinx.coroutines.flow.Flow

// Why: a watch may have nothing to play on, since the system leaves its speaker out until the person picks it.
interface WatchAudioOutput {
    val isSpeakerOffered: Boolean

    fun observeIsReady(): Flow<Boolean>

    fun openHeadphoneSettings()

    fun openSpeakerPicker()
}
