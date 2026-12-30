package com.quare.bibleplanner.core.watch.domain.model

internal data class WatchOutputModel(
    val isReady: Boolean,
    val device: WatchAudioDeviceModel?,
)
