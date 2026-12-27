package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import kotlinx.serialization.Serializable

/*
 * Why: hasPicture is false until the episode's files load. episodeCount is null, and episodes empty, until the series
 * does. celebratedCount is how many episodes were heard, to say once that the series is finished.
 */
@Serializable
internal data class LoadedEpisodePlayerState(
    val bookName: String,
    val episodeNumber: Int,
    val episodeCount: Int?,
    val title: String,
    val firstChapter: Int?,
    val lastChapter: Int?,
    val status: EpisodePlayerStatus,
    val isOffline: Boolean,
    val hasPicture: Boolean,
    val durationSeconds: Double,
    val isAudioOnly: Boolean,
    val isTranscriptOpen: Boolean,
    val transcript: List<TranscriptLineState>,
    val parts: List<EpisodePartState>,
    val episodes: List<EpisodeState>,
    val isFinished: Boolean,
    val vote: EpisodeVoteModel?,
    val download: EpisodeDownloadStatus,
    val downloadPercent: Int,
    val shareLink: String,
    val hasPrevious: Boolean,
    val next: NextEpisodeState?,
    val countdownSeconds: Int?,
    val celebratedCount: Int?,
    val settings: PlayerSettingsState,
    val shortcuts: List<PlayerShortcutState>,
    val isShortcutListOpen: Boolean,
)
