package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeImageModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.testing.media
import com.quare.bibleplanner.core.episodes.testing.timeline
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class EpisodeMiniPlayerUiModelMapperTest {
    private val mapper = EpisodeMiniPlayerUiModelMapper(TimelineResolver())
    private val firstScene = TimelineSceneModel(
        imageUrl = "https://example.test/garden.webp?grant=abc",
        imageCacheKey = "episodes/garden.webp",
        motion = SceneMotionModel.ZOOM_IN,
        fromSeconds = 0.0,
        toSeconds = 300.0,
    )
    private val secondScene = firstScene.copy(
        imageUrl = "https://example.test/river.webp?grant=abc",
        imageCacheKey = "episodes/river.webp",
        fromSeconds = 300.0,
        toSeconds = 600.0,
    )

    @Test
    fun `GIVEN an episode playing WHEN mapping at a position THEN shows its titles the scene on and the progress`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
        val position = 150.seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = position,
            isAudioOnly = false,
        )

        // Then
        assertEquals(
            EpisodeMiniPlayerUiModel(
                bookId = BookId.GEN,
                episodeNumber = 1,
                title = "Episode 1",
                seriesTitle = "GEN",
                scenes = listOf(
                    ActiveSceneModel(
                        scene = firstScene,
                        progress = 0.5,
                    ),
                ),
                isAudioOnly = false,
                thumbnailUrl = null,
                status = EpisodePlayerStatus.PLAYING,
                progress = 0.25f,
            ),
            uiModel,
        )
    }

    @Test
    fun `GIVEN audio only on WHEN mapping at a position THEN shows no scene but keeps the progress`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
        val position = 150.seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = position,
            isAudioOnly = true,
        )

        // Then
        assertEquals(emptyList(), uiModel.scenes)
        assertEquals(true, uiModel.isAudioOnly)
        assertEquals(0.25f, uiModel.progress)
    }

    @Test
    fun `GIVEN an episode with a thumbnail and audio only on WHEN mapping THEN gives its URL`() {
        // Given
        val session = sessionWithThumbnail()

        // When
        val uiModel = mapper.map(
            session = session,
            position = 150.seconds,
            isAudioOnly = true,
        )

        // Then
        assertEquals(THUMBNAIL_URL, uiModel.thumbnailUrl)
    }

    @Test
    fun `GIVEN an episode with a thumbnail and audio only off WHEN mapping THEN gives its URL`() {
        // Given
        val session = sessionWithThumbnail()

        // When
        val uiModel = mapper.map(
            session = session,
            position = 150.seconds,
            isAudioOnly = false,
        )

        // Then
        assertEquals(THUMBNAIL_URL, uiModel.thumbnailUrl)
    }

    @Test
    fun `GIVEN a live position ahead of the session position WHEN mapping THEN follows the live position`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING).copy(position = 10.seconds)
        val livePosition = 450.seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = livePosition,
            isAudioOnly = false,
        )

        // Then
        assertEquals(0.75f, uiModel.progress)
        assertEquals(
            listOf(
                ActiveSceneModel(
                    scene = secondScene,
                    progress = 0.5,
                ),
            ),
            uiModel.scenes,
        )
    }

    @Test
    fun `GIVEN a position on the cut between two scenes WHEN mapping THEN shows both scenes cross-fading`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
        val position = 300.seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = position,
            isAudioOnly = false,
        )

        // Then
        assertEquals(
            listOf(firstScene, secondScene),
            uiModel.scenes.map(ActiveSceneModel::scene),
        )
    }

    @Test
    fun `GIVEN a position past the end of the episode WHEN mapping THEN clamps it to the duration`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED)
        val position = 700.seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = position,
            isAudioOnly = false,
        )

        // Then
        assertEquals(1f, uiModel.progress)
        assertEquals(
            listOf(
                ActiveSceneModel(
                    scene = secondScene,
                    progress = 1.0,
                ),
            ),
            uiModel.scenes,
        )
    }

    @Test
    fun `GIVEN a negative position WHEN mapping THEN clamps it to the start`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
        val position = (-5).seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = position,
            isAudioOnly = false,
        )

        // Then
        assertEquals(0f, uiModel.progress)
        assertEquals(
            listOf(
                ActiveSceneModel(
                    scene = firstScene,
                    progress = 0.0,
                ),
            ),
            uiModel.scenes,
        )
    }

    @Test
    fun `GIVEN an episode whose files are not loaded yet WHEN mapping THEN shows no scenes and no thumbnail`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PREPARING).copy(media = null)
        val position = 150.seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = position,
            isAudioOnly = false,
        )

        // Then
        assertEquals(emptyList(), uiModel.scenes)
        assertNull(uiModel.thumbnailUrl)
        assertEquals(EpisodePlayerStatus.LOADING, uiModel.status)
    }

    @Test
    fun `GIVEN an episode that failed WHEN mapping THEN shows no progress`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.UNAVAILABLE)
        val position = 150.seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = position,
            isAudioOnly = false,
        )

        // Then
        assertEquals(EpisodePlayerStatus.FAILED, uiModel.status)
        assertNull(uiModel.progress)
    }

    @Test
    fun `GIVEN an episode with no duration yet WHEN mapping THEN shows zero progress`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PREPARING).copy(duration = Duration.ZERO)
        val position = 150.seconds

        // When
        val uiModel = mapper.map(
            session = session,
            position = position,
            isAudioOnly = false,
        )

        // Then
        assertEquals(0f, uiModel.progress)
    }

    private fun genesisSession(status: EpisodePlaybackStatusModel): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = 1,
        status = status,
        media = media(timeline(lines = emptyList()).copy(scenes = listOf(firstScene, secondScene))),
    )

    private fun sessionWithThumbnail(): EpisodePlaybackSessionModel {
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
        val thumbnail = EpisodeImageModel(
            url = THUMBNAIL_URL,
            cacheKey = "episodes/drawing.webp",
        )
        return session.copy(media = session.media?.copy(thumbnail = thumbnail))
    }

    private companion object {
        const val THUMBNAIL_URL = "https://example.test/drawing.webp"
    }
}
