package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel

internal fun EpisodeRowUiModel.toState(): EpisodeState = EpisodeState(
    number = number,
    title = title,
    imageUrl = thumbnailUrl,
    firstChapter = firstChapter,
    lastChapter = lastChapter,
    minutes = durationMinutes,
    percent = progressPercent,
    isFinished = isFinished,
    isLocked = isLocked,
    playback = playback,
    download = download.toStatus(),
    downloadPercent = download.toPercent(),
)

internal fun EpisodeRowDownload.toStatus(): EpisodeDownloadStatus = when (this) {
    EpisodeRowDownload.Hidden -> EpisodeDownloadStatus.Unavailable
    EpisodeRowDownload.NotDownloaded -> EpisodeDownloadStatus.None
    is EpisodeRowDownload.Downloading -> EpisodeDownloadStatus.Downloading
    EpisodeRowDownload.Downloaded -> EpisodeDownloadStatus.Downloaded
}

internal fun EpisodeRowDownload.toPercent(): Int = (this as? EpisodeRowDownload.Downloading)?.percent ?: 0
