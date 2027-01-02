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
    // Why: what keeps the version from downloading, null while nothing does.
    val problem: ChapterProblemState?,
    val canReadDownloaded: Boolean,
    // Why: a download the person paused or never asked for waits, instead of going on once the connection is back.
    val isResumedWhenFixed: Boolean,
)
