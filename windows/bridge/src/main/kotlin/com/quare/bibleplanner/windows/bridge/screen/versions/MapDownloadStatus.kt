package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel

internal fun DownloadStatusModel.toState(): DownloadState {
    val inProgress = this as? DownloadStatusModel.InProgress
    return DownloadState(
        status = when (this) {
            DownloadStatusModel.NotStarted -> DownloadStatus.NotStarted
            is DownloadStatusModel.InProgress.Downloading -> DownloadStatus.Downloading
            is DownloadStatusModel.InProgress.Paused -> DownloadStatus.Paused
            DownloadStatusModel.Downloaded -> DownloadStatus.Downloaded
        },
        progress = inProgress?.progress ?: 0f,
        progressText = inProgress?.progressStr.orEmpty(),
    )
}
