package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeWatchAudioOutput(
    override val isSpeakerOffered: Boolean,
    isReady: Boolean,
) : WatchAudioOutput {
    val isReady = MutableStateFlow(isReady)
    var headphoneSettingsOpenings = 0
        private set
    var speakerPickerOpenings = 0
        private set

    override fun observeIsReady(): Flow<Boolean> = isReady

    override fun openHeadphoneSettings() {
        headphoneSettingsOpenings++
    }

    override fun openSpeakerPicker() {
        speakerPickerOpenings++
    }
}
