package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.IsListeningInProgress
import kotlinx.coroutines.flow.StateFlow

internal class IsListeningInProgressUseCase(
    private val chapterState: StateFlow<ChapterListeningStateModel>,
    private val episodeState: StateFlow<EpisodePlaybackStateModel>,
) : IsListeningInProgress {
    override fun invoke(): Boolean = isChapterInProgress() || isEpisodeInProgress()

    private fun isChapterInProgress(): Boolean = chapterState.value.session?.let { session ->
        session.isPlaying || session.status == ListeningStatusModel.INTERRUPTED
    } ?: false

    private fun isEpisodeInProgress(): Boolean = episodeState.value.session?.let { session ->
        session.isPlaying || session.status == EpisodePlaybackStatusModel.INTERRUPTED
    } ?: false
}
