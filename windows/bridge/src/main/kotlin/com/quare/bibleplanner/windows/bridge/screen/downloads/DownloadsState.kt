package com.quare.bibleplanner.windows.bridge.screen.downloads

import kotlinx.serialization.Serializable

// Why: progress is of all the downloads under way together, from 0 to 1, since the taskbar has one bar; null with none.
@Serializable
internal data class DownloadsState(
    val progress: Float?,
)
