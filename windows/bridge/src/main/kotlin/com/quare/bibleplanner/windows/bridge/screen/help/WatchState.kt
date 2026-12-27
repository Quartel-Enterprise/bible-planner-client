package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchStatus
import kotlinx.serialization.Serializable

@Serializable
internal data class WatchState(
    val code: String,
    val status: ConnectWatchStatus,
    val canConnect: Boolean,
    val isBusy: Boolean,
)
