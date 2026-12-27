package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.ActiveElementModel
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineElementModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridCellModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridRowModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineListItemModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSubtitleUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class EpisodePlayerFrameMapperTest {
    private val mapper = EpisodePlayerMapper()
    private val loaded = createLoadedPlayerState()
    private val scene = TimelineSceneModel(
        imageUrl = "https://example.com/a.webp?grant=1",
        imageCacheKey = "https://example.com/a.webp",
        motion = SceneMotionModel.ZOOM_IN,
        fromSeconds = 10.0,
        toSeconds = 20.0,
    )
    private val emptyElement = StageElementState(
        kind = StageElementKind.Title,
        kicker = null,
        text = null,
        reference = null,
        rows = emptyList(),
        highlightedColumns = emptyList(),
        items = emptyList(),
    )

    @Test
    fun `GIVEN a player with nothing loaded WHEN mapping its frame THEN there is none`() {
        // Given
        val states = listOf(
            EpisodePlayerUiState.Loading(isTheaterModeEnabled = false),
            EpisodePlayerUiState.Stopped(
                bookName = "Genesis",
                episodeNumber = 2,
                title = "The fall",
                isTheaterModeEnabled = false,
            ),
        )

        // When
        val frames = states.mapNotNull(mapper::mapFrameOrNull)

        // Then
        assertEquals(emptyList(), frames)
    }

    @Test
    fun `GIVEN an episode whose files did not load WHEN mapping its frame THEN only has the position`() {
        // Given
        val state = loaded.copy(position = 3.seconds)

        // When
        val frame = mapper.mapFrameOrNull(state)

        // Then
        assertEquals(
            PlayerFrameState(
                positionSeconds = 3.0,
                scenes = emptyList(),
                elements = emptyList(),
                subtitle = null,
                speakerName = null,
                lineNumber = null,
                partIndex = null,
                sleepTimerSeconds = null,
                shareLinkAtPosition = null,
            ),
            frame,
        )
    }

    @Test
    fun `GIVEN a playing episode WHEN mapping its frame THEN has everything that moves`() {
        // Given
        val state = loaded.copy(
            position = 12_500.milliseconds,
            frame = emptyFrame.copy(
                scenes = listOf(
                    ActiveSceneModel(
                        scene = scene,
                        progress = 0.25,
                    ),
                ),
            ),
            subtitle = EpisodeSubtitleUiModel(
                text = "A line",
                speakerName = "Bia",
            ),
            speakerName = "Ana",
            currentLineNumber = 7,
            currentTimelinePartIndex = 1,
            sleepTimer = loaded.sleepTimer.copy(
                selectedOption = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                remaining = 899.seconds,
            ),
            shareLinkAtPosition = "https://example.com/e/gen/2?t=12",
        )

        // When
        val frame = mapper.mapFrameOrNull(state)

        // Then
        assertEquals(
            PlayerFrameState(
                positionSeconds = 12.5,
                scenes = listOf(
                    StageSceneState(
                        key = "https://example.com/a.webp@10.0",
                        imageUrl = "https://example.com/a.webp?grant=1",
                        motion = SceneMotionModel.ZOOM_IN,
                        progress = 0.25,
                    ),
                ),
                elements = emptyList(),
                subtitle = StageSubtitleState(
                    text = "A line",
                    speakerName = "Bia",
                ),
                speakerName = "Ana",
                lineNumber = 7,
                partIndex = 1,
                sleepTimerSeconds = 899,
                shareLinkAtPosition = "https://example.com/e/gen/2?t=12",
            ),
            frame,
        )
    }

    @Test
    fun `GIVEN a scene whose grant was renewed WHEN mapping both THEN the key stays and the address changes`() {
        // Given
        val renewed = scene.copy(imageUrl = "https://example.com/a.webp?grant=2")

        // When
        val scenes = mapScenes(scene, renewed)

        // Then
        assertEquals(scenes.first().key, scenes.last().key)
        assertEquals(listOf(scene.imageUrl, renewed.imageUrl), scenes.map(StageSceneState::imageUrl))
    }

    @Test
    fun `GIVEN two scenes of the same picture at different times WHEN mapping both THEN their keys differ`() {
        // Given
        val later = scene.copy(
            fromSeconds = 20.0,
            toSeconds = 30.0,
        )

        // When
        val scenes = mapScenes(scene, later)

        // Then
        assertNotEquals(scenes.first().key, scenes.last().key)
    }

    @Test
    fun `GIVEN a title a quote and an end card WHEN mapping them THEN each sets the fields it draws`() {
        // Given
        val elements = listOf(
            TimelineElementModel.Title(
                kicker = "Part 1",
                title = "The garden",
                reference = "Genesis 2",
                fromSeconds = 0.0,
                toSeconds = 5.0,
            ),
            TimelineElementModel.Quote(
                text = "A verse",
                reference = "Genesis 3:1",
                fromSeconds = 0.0,
                toSeconds = 5.0,
            ),
            TimelineElementModel.EndCard(
                title = "Next: the flood",
                subtitle = "Episode 3",
                fromSeconds = 0.0,
                toSeconds = Double.POSITIVE_INFINITY,
            ),
        )

        // When
        val mapped = elements.map(::mapElement)

        // Then
        assertEquals(
            listOf(
                emptyElement.copy(
                    kind = StageElementKind.Title,
                    kicker = "Part 1",
                    text = "The garden",
                    reference = "Genesis 2",
                ),
                emptyElement.copy(
                    kind = StageElementKind.Quote,
                    text = "A verse",
                    reference = "Genesis 3:1",
                ),
                emptyElement.copy(
                    kind = StageElementKind.EndCard,
                    kicker = "Episode 3",
                    text = "Next: the flood",
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a grid with a row still to come WHEN mapping it THEN has only the rows in view`() {
        // Given
        val grid = TimelineElementModel.Grid(
            rows = listOf("Day 1", null, "Day 3").mapIndexed { index, label ->
                TimelineGridRowModel(
                    label = label,
                    appearsAtSeconds = index.toDouble(),
                    cells = listOf(
                        TimelineGridCellModel(
                            kicker = "Morning",
                            text = "Light $index",
                        ),
                        TimelineGridCellModel(
                            kicker = null,
                            text = "Sky $index",
                        ),
                    ),
                )
            },
            highlights = emptyList(),
            fromSeconds = 0.0,
            toSeconds = 5.0,
        )

        // When
        val mapped = mapElement(
            element = grid,
            visibleParts = 2,
            highlightedColumns = setOf(1, 0),
        )

        // Then
        assertEquals(
            emptyElement.copy(
                kind = StageElementKind.Grid,
                rows = listOf("Day 1", null).mapIndexed { index, label ->
                    StageRowState(
                        label = label,
                        cells = listOf(
                            StageItemState(
                                text = "Light $index",
                                caption = "Morning",
                            ),
                            StageItemState(
                                text = "Sky $index",
                                caption = null,
                            ),
                        ),
                    )
                },
                highlightedColumns = listOf(0, 1),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a list with an item still to come WHEN mapping it THEN has its heading and the items in view`() {
        // Given
        val list = TimelineElementModel.ItemList(
            heading = "The rivers",
            items = listOf("Pishon" to "Havilah", "Gihon" to null, "Tigris" to null).mapIndexed { index, item ->
                TimelineListItemModel(
                    text = item.first,
                    caption = item.second,
                    appearsAtSeconds = index.toDouble(),
                )
            },
            fromSeconds = 0.0,
            toSeconds = 5.0,
        )

        // When
        val mapped = mapElement(
            element = list,
            visibleParts = 2,
        )

        // Then
        assertEquals(
            emptyElement.copy(
                kind = StageElementKind.List,
                text = "The rivers",
                items = listOf(
                    StageItemState(
                        text = "Pishon",
                        caption = "Havilah",
                    ),
                    StageItemState(
                        text = "Gihon",
                        caption = null,
                    ),
                ),
            ),
            mapped,
        )
    }

    private fun mapScenes(vararg scenes: TimelineSceneModel): List<StageSceneState> = scenes.map { shown ->
        val state = loaded.copy(
            frame = emptyFrame.copy(
                scenes = listOf(
                    ActiveSceneModel(
                        scene = shown,
                        progress = 0.5,
                    ),
                ),
            ),
        )
        requireNotNull(mapper.mapFrameOrNull(state)).scenes.single()
    }

    private fun mapElement(
        element: TimelineElementModel,
        visibleParts: Int = 0,
        highlightedColumns: Set<Int> = emptySet(),
    ): StageElementState {
        val state = loaded.copy(
            frame = emptyFrame.copy(
                elements = listOf(
                    ActiveElementModel(
                        element = element,
                        visibleParts = visibleParts,
                        highlightedColumns = highlightedColumns,
                    ),
                ),
            ),
        )
        return requireNotNull(mapper.mapFrameOrNull(state)).elements.single()
    }
}
