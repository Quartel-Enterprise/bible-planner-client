package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import kotlinx.serialization.Serializable

// Why: the chapters are null for an episode about none, like a book's introduction. Percents go from 0 to 100.
@Serializable
internal data class EpisodeState(
    val number: Int,
    val title: String,
    val imageUrl: String?,
    val firstChapter: Int?,
    val lastChapter: Int?,
    val minutes: Int,
    val percent: Int,
    val isFinished: Boolean,
    val isLocked: Boolean,
    val playback: EpisodeRowPlayback,
    val download: EpisodeDownloadStatus,
    val downloadPercent: Int,
)
