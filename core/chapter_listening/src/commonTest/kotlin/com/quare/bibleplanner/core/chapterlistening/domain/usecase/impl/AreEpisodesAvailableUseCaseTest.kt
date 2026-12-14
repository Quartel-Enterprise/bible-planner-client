package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration

internal class AreEpisodesAvailableUseCaseTest {
    private lateinit var useCase: AreEpisodesAvailableUseCase

    @Test
    fun `GIVEN a player that streams WHEN checking THEN episodes are available`() {
        // Given
        prepareScenario(isSupported = true)

        // When
        val isAvailable = useCase()

        // Then
        assertTrue(isAvailable)
    }

    @Test
    fun `GIVEN a player that cannot stream WHEN checking THEN episodes are not available`() {
        // Given
        prepareScenario(isSupported = false)

        // When
        val isAvailable = useCase()

        // Then
        assertFalse(isAvailable)
    }

    private fun prepareScenario(isSupported: Boolean) {
        useCase = AreEpisodesAvailableUseCase(
            episodePlaybackController = UnusedEpisodePlaybackController(isSupported),
        )
    }
}

private class UnusedEpisodePlaybackController(
    override val isSupported: Boolean,
) : EpisodePlaybackController {
    override val state: StateFlow<EpisodePlaybackStateModel> get() = error("unused")
    override val events: Flow<ChapterListeningEventModel> get() = error("unused")
    override val currentPosition: Duration get() = error("unused")

    override fun startEpisode(request: EpisodePlaybackRequestModel) = error("unused")

    override fun togglePlayPause() = error("unused")

    override fun seekTo(position: Duration) = error("unused")

    override fun skipForward() = error("unused")

    override fun skipBackward() = error("unused")

    override fun setSpeed(speed: Float) = error("unused")

    override fun setSleepTimer(option: ListeningSleepTimerOption) = error("unused")

    override fun stop() = error("unused")
}
