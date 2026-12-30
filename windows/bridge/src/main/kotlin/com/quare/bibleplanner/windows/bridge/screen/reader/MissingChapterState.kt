package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.windows.bridge.screen.versions.DownloadState
import kotlinx.serialization.Serializable

// Why: the chapter isn't on this device in the selected version, which can be downloaded.
@Serializable
internal data class MissingChapterState(
    val versionName: String,
    val download: DownloadState,
    val sizeInBytes: Long?,
    val isStalled: Boolean,
)
