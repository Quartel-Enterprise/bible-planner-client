package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.AreEpisodesAvailable

// Why: an episode can't be heard where the player can't stream it, so the tab and the book section stay hidden there.
internal class AreEpisodesAvailableUseCase(
    private val episodePlaybackController: EpisodePlaybackController,
) : AreEpisodesAvailable {
    override fun invoke(): Boolean = episodePlaybackController.isSupported
}
