package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodePlayerActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            EpisodePlayerAction.Frame(
                PlayerFrameState(
                    positionSeconds = 12.5,
                    scenes = listOf(
                        StageSceneState(
                            key = "a.webp@10.0",
                            imageUrl = "https://example.com/a.webp",
                            motion = SceneMotionModel.ZOOM_IN,
                            progress = 0.25,
                        ),
                    ),
                    elements = listOf(
                        StageElementState(
                            kind = StageElementKind.Quote,
                            kicker = "A kicker",
                            text = "A verse",
                            reference = "Genesis 3:1",
                            rows = listOf(
                                StageRowState(
                                    label = "Day 1",
                                    cells = listOf(
                                        StageItemState(
                                            text = "Light",
                                            caption = "Morning",
                                        ),
                                    ),
                                ),
                            ),
                            highlightedColumns = listOf(1),
                            items = listOf(
                                StageItemState(
                                    text = "An item",
                                    caption = null,
                                ),
                            ),
                        ),
                    ),
                    subtitle = StageSubtitleState(
                        text = "A line",
                        speakerName = "Ana",
                    ),
                    speakerName = "Ana",
                    lineNumber = 7,
                    partIndex = 0,
                    sleepTimerSeconds = 899,
                    shareLinkAtPosition = "https://example.com/e/gen/2?t=12",
                ),
            ),
            EpisodePlayerAction.Notice(EpisodeNotice.DownloadFailed(isStorageFull = true)),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(EpisodePlayerAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("episode-player-actions.jsonl"), lines)
    }
}
