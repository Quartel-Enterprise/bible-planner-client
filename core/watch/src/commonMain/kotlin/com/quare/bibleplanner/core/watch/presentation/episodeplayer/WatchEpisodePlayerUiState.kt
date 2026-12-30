package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason

sealed interface WatchEpisodePlayerUiState {
    data object Loading : WatchEpisodePlayerUiState

    data class NoOutput(
        val isSpeakerOffered: Boolean,
    ) : WatchEpisodePlayerUiState

    data class Preparing(
        val title: String?,
    ) : WatchEpisodePlayerUiState

    /*
     * Why: whole seconds, so the screen isn't redrawn on every tick of the player. episodeCount and chapterNumber are
     * null when the series couldn't be read, as with an episode already playing opened without a connection, and so is
     * coverUrl, the episode's picture on the server. progress goes from 0 to 1.
     */
    data class Player(
        val bookId: BookId,
        val episodeNumber: Int,
        val episodeCount: Int?,
        val title: String,
        val coverUrl: String?,
        val caption: String?,
        val isPlaying: Boolean,
        val positionSeconds: Long,
        val durationSeconds: Long,
        val progress: Float,
        val speed: Float,
        val sleepTimer: ListeningSleepTimerOption,
        val isCaptionShown: Boolean,
        val isCompleted: Boolean,
        val chapterNumber: Int?,
        val nextEpisode: WatchNextEpisodeModel?,
        val outputDevice: WatchAudioDeviceModel?,
    ) : WatchEpisodePlayerUiState

    // Why: no countdown when it was cancelled or when the sleep timer ended this episode.
    data class Finished(
        val nextEpisode: WatchNextEpisodeModel?,
        val countdownSeconds: Int?,
    ) : WatchEpisodePlayerUiState

    data object Locked : WatchEpisodePlayerUiState

    data class Unavailable(
        val reason: WatchEpisodesUnavailableReason,
    ) : WatchEpisodePlayerUiState
}
