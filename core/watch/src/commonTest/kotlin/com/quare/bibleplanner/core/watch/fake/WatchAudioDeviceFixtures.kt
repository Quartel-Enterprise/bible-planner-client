package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel

internal val headphones = WatchAudioDeviceModel(
    name = "Galaxy Buds",
    isWatchSpeaker = false,
)

internal val watchSpeaker = WatchAudioDeviceModel(
    name = "Watch speaker",
    isWatchSpeaker = true,
)
