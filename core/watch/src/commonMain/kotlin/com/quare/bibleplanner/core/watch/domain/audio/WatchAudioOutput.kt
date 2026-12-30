package com.quare.bibleplanner.core.watch.domain.audio

import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import kotlinx.coroutines.flow.Flow

// Why: a watch may have nothing to play on, since the system leaves its speaker out until the person picks it.
interface WatchAudioOutput {
    val isSpeakerOffered: Boolean

    fun observeIsReady(): Flow<Boolean>

    // Why: null when the system names none, and the players then only say that there is an output.
    fun observeDevice(): Flow<WatchAudioDeviceModel?>

    fun openHeadphoneSettings()

    fun openSpeakerPicker()

    // Why: apart from the two above, which look for a first output: this one changes the output of what is playing.
    fun openOutputPicker()
}
