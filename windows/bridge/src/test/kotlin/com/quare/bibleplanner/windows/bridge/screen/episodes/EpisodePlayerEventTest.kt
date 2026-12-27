package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedChangeSource
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class EpisodePlayerEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("episode-player-events.jsonl")

        // When
        val events = lines.map(::decode)

        // Then
        assertEquals(
            listOf(
                EpisodePlayerEvent.PlayPause,
                EpisodePlayerEvent.SkipBackward,
                EpisodePlayerEvent.SkipForward,
                EpisodePlayerEvent.Seek(12.5),
                EpisodePlayerEvent.Retry,
                EpisodePlayerEvent.Replay,
                EpisodePlayerEvent.PreviousEpisode,
                EpisodePlayerEvent.NextEpisode,
                EpisodePlayerEvent.CancelCountdown,
                EpisodePlayerEvent.OpenEpisode(2),
                EpisodePlayerEvent.OpenLine(7),
                EpisodePlayerEvent.OpenPart(7),
                EpisodePlayerEvent.OpenReference("Genesis 3:1"),
                EpisodePlayerEvent.SetAudioOnly(true),
                EpisodePlayerEvent.SetTranscriptOpen(true),
                EpisodePlayerEvent.SetSubtitles(false),
                EpisodePlayerEvent.SetSpeakerNames(true),
                EpisodePlayerEvent.SetAutoPlay(false),
                EpisodePlayerEvent.SelectLanguage("pt-BR"),
                EpisodePlayerEvent.SetSpeed(
                    speed = 1.25f,
                    source = EpisodeSpeedChangeSource.PRESET,
                ),
                EpisodePlayerEvent.SetSleepTimer(ListeningSleepTimerOption.END_OF_CHAPTER),
                EpisodePlayerEvent.CastVote(EpisodeVoteModel.DISLIKE),
                EpisodePlayerEvent.SetFinished(
                    episodeNumber = 2,
                    isFinished = true,
                ),
                EpisodePlayerEvent.Download(2),
                EpisodePlayerEvent.CancelDownload(2),
                EpisodePlayerEvent.DeleteDownload(2),
                EpisodePlayerEvent.LinkCopied(true),
                EpisodePlayerEvent.PressShortcut(
                    shortcut = EpisodePlayerShortcut.SKIP_FORWARD,
                    isRepeat = true,
                ),
                EpisodePlayerEvent.PressPercent(30),
                EpisodePlayerEvent.OpenShortcutList,
                EpisodePlayerEvent.DismissShortcutList,
                EpisodePlayerEvent.Celebrated(16),
                EpisodePlayerEvent.SetShown(true),
                EpisodePlayerEvent.SetVisible(false),
                EpisodePlayerEvent.Back,
                EpisodePlayerEvent.SetTheater(true),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a shortcut that does not exist WHEN decoding THEN it is refused`() {
        // Given
        val line = """{"type":"pressShortcut","shortcut":"DANCE","isRepeat":false}"""

        // When
        val result = runCatching { decode(line) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    private fun decode(line: String): EpisodePlayerEvent = Json.decodeFromString(EpisodePlayerEvent.serializer(), line)
}
