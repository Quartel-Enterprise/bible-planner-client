package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodePlayerStateTest {
    @Test
    fun `GIVEN a player with every field WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = EpisodePlayerState(
            stopped = StoppedEpisodeState(
                bookName = "Genesis",
                episodeNumber = 3,
                title = "The flood",
            ),
            loaded = LoadedEpisodePlayerState(
                bookName = "Genesis",
                episodeNumber = 2,
                episodeCount = 16,
                title = "The fall",
                firstChapter = 3,
                lastChapter = 5,
                status = EpisodePlayerStatus.ENDED,
                isOffline = true,
                hasPicture = true,
                durationSeconds = 900.5,
                isAudioOnly = true,
                isTranscriptOpen = true,
                transcript = listOf(
                    TranscriptLineState(
                        number = 7,
                        speakerName = "Ana",
                        startSeconds = 12.5,
                        text = "A line",
                    ),
                ),
                parts = listOf(
                    EpisodePartState(
                        lineNumber = 7,
                        title = "The garden",
                        startSeconds = 12.5,
                    ),
                ),
                episodes = listOf(
                    EpisodeState(
                        number = 2,
                        title = "The fall",
                        imageUrl = null,
                        firstChapter = 3,
                        lastChapter = 5,
                        minutes = 15,
                        percent = 100,
                        isFinished = true,
                        isLocked = false,
                        playback = EpisodeRowPlayback.PLAYING,
                        download = EpisodeDownloadStatus.Downloading,
                        downloadPercent = 30,
                    ),
                ),
                isFinished = true,
                vote = EpisodeVoteModel.LIKE,
                download = EpisodeDownloadStatus.Downloading,
                downloadPercent = 30,
                shareLink = "https://example.com/e/gen/2",
                hasPrevious = true,
                next = NextEpisodeState(
                    number = 3,
                    title = "The flood",
                    isLocked = true,
                ),
                countdownSeconds = 5,
                celebratedCount = 16,
                settings = PlayerSettingsState(
                    areSubtitlesOn = true,
                    areSpeakerNamesOn = false,
                    isAutoPlayOn = true,
                    language = "pt-BR",
                    languages = listOf("pt-BR", "en"),
                    speed = 1.25f,
                    speeds = listOf(1f, 1.25f),
                    sleepTimer = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                    sleepTimerOptions = listOf(
                        ListeningSleepTimerOption.OFF,
                        ListeningSleepTimerOption.FIFTEEN_MINUTES,
                    ),
                ),
                shortcuts = listOf(
                    PlayerShortcutState(
                        shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
                        keys = listOf("space", "k"),
                        skippedSeconds = null,
                    ),
                    PlayerShortcutState(
                        shortcut = EpisodePlayerShortcut.SKIP_BACKWARD_SHORT,
                        keys = listOf("left"),
                        skippedSeconds = -5,
                    ),
                ),
                isShortcutListOpen = true,
            ),
            isTheaterOn = true,
        )

        // When
        val json = Json.encodeToString(EpisodePlayerState.serializer(), state)

        // Then
        assertEquals(readContractLines("episode-player-state.json").single(), json)
    }
}
