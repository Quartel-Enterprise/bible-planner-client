package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.Serializable

// Why: isWaitingForDownload marks the version picked on another device, selected here once it is downloaded.
@Serializable
internal data class VersionState(
    val id: String,
    val name: String,
    val isSelected: Boolean,
    val isWaitingForDownload: Boolean,
    val hasPendingUpdate: Boolean,
    val download: DownloadState,
    val sizeInBytes: Long?,
)
