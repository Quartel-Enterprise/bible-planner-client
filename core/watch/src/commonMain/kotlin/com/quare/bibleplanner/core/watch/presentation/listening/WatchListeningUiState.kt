package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption

sealed interface WatchListeningUiState {
    data object Loading : WatchListeningUiState

    data class NoOutput(
        val isSpeakerOffered: Boolean,
    ) : WatchListeningUiState

    data class Preparing(
        val title: String,
    ) : WatchListeningUiState

    data class Player(
        val title: String,
        val verseNumber: Int,
        val lastVerseNumber: Int,
        val verseText: String,
        val readRange: IntRange?,
        val isPlaying: Boolean,
        val remainingMinutes: Int,
        val settings: ChapterListeningSettingsModel,
        val sleepTimer: ListeningSleepTimerOption,
    ) : WatchListeningUiState

    // Why: nextTitle is the chapter already playing, when the reading goes on by itself.
    data class Finished(
        val title: String,
        val nextTitle: String?,
        val canMarkAsRead: Boolean,
    ) : WatchListeningUiState

    data class LimitReached(
        val isFreeChapterUsed: Boolean,
    ) : WatchListeningUiState

    data class Unavailable(
        val reason: WatchListeningUnavailableReason,
        val versionId: String,
    ) : WatchListeningUiState
}
