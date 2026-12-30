package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeWatchAudioOutput(
    override val isSpeakerOffered: Boolean,
    isReady: Boolean,
) : WatchAudioOutput {
    val isReady = MutableStateFlow(isReady)
    val device = MutableStateFlow<WatchAudioDeviceModel?>(null)
    var headphoneSettingsOpenings = 0
        private set
    var speakerPickerOpenings = 0
        private set
    var outputPickerOpenings = 0
        private set

    override fun observeIsReady(): Flow<Boolean> = isReady

    override fun observeDevice(): Flow<WatchAudioDeviceModel?> = device

    override fun openHeadphoneSettings() {
        headphoneSettingsOpenings++
    }

    override fun openSpeakerPicker() {
        speakerPickerOpenings++
    }

    override fun openOutputPicker() {
        outputPickerOpenings++
    }
}
