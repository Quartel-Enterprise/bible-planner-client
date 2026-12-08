package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveAreEpisodesAvailable
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveIsEpisodesEnabled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/*
 * Why: an episode can't be heard where the player can't stream it, nor browsed where the platform's own Episodes
 * screens aren't built yet, so the tab and the book section stay hidden there.
 */
internal class ObserveAreEpisodesAvailableUseCase(
    private val observeIsEpisodesEnabled: ObserveIsEpisodesEnabled,
    private val episodePlaybackController: EpisodePlaybackController,
    private val areEpisodeScreensPending: Boolean,
) : ObserveAreEpisodesAvailable {
    override fun invoke(): Flow<Boolean> = if (episodePlaybackController.isSupported && !areEpisodeScreensPending) {
        observeIsEpisodesEnabled()
    } else {
        flowOf(false)
    }
}
