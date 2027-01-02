package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SeriesStateTest {
    @Test
    fun `GIVEN a loaded series WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = SeriesState(
            content = EpisodesContent.Loaded,
            loaded = LoadedSeriesState(
                bookId = "GEN",
                name = "Genesis",
                imageUrl = "https://example.com/gen.webp",
                areCoverAnimationsEnabled = true,
                finishedCount = 2,
                episodeCount = 2,
                percent = 100,
                isFinished = true,
                celebratedCount = 2,
                continueAction = ContinueActionState(
                    episodeNumber = 1,
                    kind = ContinueEpisodeKind.LISTEN_AGAIN,
                ),
                parts = listOf(
                    SeriesPartState(
                        isIntroduction = true,
                        title = null,
                        episodes = listOf(
                            EpisodeState(
                                number = 1,
                                title = "Introduction to Genesis",
                                imageUrl = "https://example.com/1.webp",
                                firstChapter = null,
                                lastChapter = null,
                                minutes = 8,
                                percent = 100,
                                isFinished = true,
                                isLocked = false,
                                playback = EpisodeRowPlayback.PLAYING,
                                download = EpisodeDownloadStatus.Downloaded,
                                downloadPercent = 0,
                            ),
                        ),
                    ),
                    SeriesPartState(
                        isIntroduction = false,
                        title = "The beginnings",
                        episodes = emptyList(),
                    ),
                ),
                downloads = EpisodeDownloadsState(
                    episodes = listOf(
                        DownloadedEpisodeState(
                            bookId = "EXO",
                            bookName = "Exodus",
                            episodeNumber = 3,
                            language = "pt-BR",
                            bytes = 12_582_912,
                        ),
                    ),
                    totalBytes = 12_582_912,
                ),
            ),
            failureCause = ConnectionCause.CaptivePortal,
        )

        // When
        val json = Json.encodeToString(SeriesState.serializer(), state)

        // Then
        assertEquals(readContractLines("series-state.json").single(), json)
    }
}
