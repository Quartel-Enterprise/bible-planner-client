package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

// The system never says which device the sound comes out of, not even that it has no name for it.
internal class UnansweredDeviceAudioOutput(
    audioOutput: WatchAudioOutput,
) : WatchAudioOutput by audioOutput {
    override fun observeDevice(): Flow<WatchAudioDeviceModel?> = MutableSharedFlow()
}
