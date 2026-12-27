package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareMethod
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareSource
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedChangeSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodePlayerEventMapperTest {
    private val mapper = EpisodePlayerMapper()
    private val loaded = createLoadedPlayerState()

    @Test
    fun `GIVEN the events without values WHEN mapping THEN each becomes the shared one`() {
        // Given
        val events = listOf(
            EpisodePlayerEvent.PlayPause,
            EpisodePlayerEvent.SkipBackward,
            EpisodePlayerEvent.SkipForward,
            EpisodePlayerEvent.Retry,
            EpisodePlayerEvent.Replay,
            EpisodePlayerEvent.PreviousEpisode,
            EpisodePlayerEvent.NextEpisode,
            EpisodePlayerEvent.CancelCountdown,
            EpisodePlayerEvent.OpenShortcutList,
            EpisodePlayerEvent.DismissShortcutList,
            EpisodePlayerEvent.Back,
        )

        // When
        val mapped = events.map(::map)

        // Then
        assertEquals(
            listOf<EpisodePlayerUiEvent?>(
                EpisodePlayerUiEvent.OnPlayPauseClick,
                EpisodePlayerUiEvent.OnSkipBackwardClick,
                EpisodePlayerUiEvent.OnSkipForwardClick,
                EpisodePlayerUiEvent.OnRetryClick,
                EpisodePlayerUiEvent.OnReplayClick,
                EpisodePlayerUiEvent.OnPreviousEpisodeClick,
                EpisodePlayerUiEvent.OnNextEpisodeClick,
                EpisodePlayerUiEvent.OnCountdownCancelClick,
                EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SHORTCUTS),
                EpisodePlayerUiEvent.OnSheetDismiss,
                EpisodePlayerUiEvent.OnCloseClick,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the events with values WHEN mapping THEN each becomes the shared one with its own`() {
        // Given
        val events = listOf(
            EpisodePlayerEvent.Seek(12.5),
            EpisodePlayerEvent.OpenEpisode(3),
            EpisodePlayerEvent.OpenLine(7),
            EpisodePlayerEvent.OpenPart(8),
            EpisodePlayerEvent.OpenReference("Genesis 3:1"),
            EpisodePlayerEvent.SelectLanguage("pt-BR"),
            EpisodePlayerEvent.SetSpeed(
                speed = 1.25f,
                source = EpisodeSpeedChangeSource.SLIDER,
            ),
            EpisodePlayerEvent.SetSleepTimer(ListeningSleepTimerOption.END_OF_CHAPTER),
            EpisodePlayerEvent.CastVote(EpisodeVoteModel.DISLIKE),
            EpisodePlayerEvent.Download(4),
            EpisodePlayerEvent.CancelDownload(5),
            EpisodePlayerEvent.DeleteDownload(6),
            EpisodePlayerEvent.PressShortcut(
                shortcut = EpisodePlayerShortcut.SKIP_FORWARD,
                isRepeat = true,
            ),
            EpisodePlayerEvent.PressPercent(30),
            EpisodePlayerEvent.Celebrated(16),
        )

        // When
        val mapped = events.map(::map)

        // Then
        assertEquals(
            listOf<EpisodePlayerUiEvent?>(
                EpisodePlayerUiEvent.OnSeek(12.5),
                EpisodePlayerUiEvent.OnEpisodeRowClick(3),
                EpisodePlayerUiEvent.OnTranscriptLineClick(7),
                EpisodePlayerUiEvent.OnTimelinePartClick(8),
                EpisodePlayerUiEvent.OnReferenceClick("Genesis 3:1"),
                EpisodePlayerUiEvent.OnLanguageClick(Language.PORTUGUESE_BRAZIL),
                EpisodePlayerUiEvent.OnSpeedChange(
                    speed = 1.25f,
                    source = EpisodeSpeedChangeSource.SLIDER,
                ),
                EpisodePlayerUiEvent.OnSleepTimerClick(ListeningSleepTimerOption.END_OF_CHAPTER),
                EpisodePlayerUiEvent.OnVoteClick(EpisodeVoteModel.DISLIKE),
                EpisodePlayerUiEvent.OnDownloadClick(4),
                EpisodePlayerUiEvent.OnCancelDownloadClick(5),
                EpisodePlayerUiEvent.OnDeleteDownloadClick(6),
                EpisodePlayerUiEvent.OnShortcutPress(
                    shortcut = EpisodePlayerShortcut.SKIP_FORWARD,
                    isRepeat = true,
                ),
                EpisodePlayerUiEvent.OnShortcutPercentPress(30),
                EpisodePlayerUiEvent.OnSeriesCompletedShown(16),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN every switch turned on and off WHEN mapping THEN each becomes the shared one with its value`() {
        // Given
        val events = listOf(true, false).flatMap { isOn ->
            listOf(
                EpisodePlayerEvent.SetAudioOnly(isOn),
                EpisodePlayerEvent.SetSubtitles(isOn),
                EpisodePlayerEvent.SetSpeakerNames(isOn),
                EpisodePlayerEvent.SetAutoPlay(isOn),
                EpisodePlayerEvent.SetTheater(isOn),
                EpisodePlayerEvent.SetShown(isOn),
                EpisodePlayerEvent.SetVisible(isOn),
            )
        }

        // When
        val mapped = events.map(::map)

        // Then
        assertEquals(
            listOf(true, false).flatMap { isOn ->
                listOf<EpisodePlayerUiEvent?>(
                    EpisodePlayerUiEvent.OnAudioOnlyToggle(isOn),
                    EpisodePlayerUiEvent.OnSubtitlesToggle(isOn),
                    EpisodePlayerUiEvent.OnSpeakerNameToggle(isOn),
                    EpisodePlayerUiEvent.OnAutoPlayNextToggle(isOn),
                    EpisodePlayerUiEvent.OnTheaterModeToggle(isOn),
                    EpisodePlayerUiEvent.OnShownChange(isOn),
                    EpisodePlayerUiEvent.OnVisibleChange(isOn),
                )
            },
            mapped,
        )
    }

    @Test
    fun `GIVEN the transcript turned on and off WHEN mapping THEN it opens and closes`() {
        // Given
        val events = listOf(true, false).map(EpisodePlayerEvent::SetTranscriptOpen)

        // When
        val mapped = events.map(::map)

        // Then
        assertEquals(
            listOf<EpisodePlayerUiEvent?>(
                EpisodePlayerUiEvent.OnTranscriptOpen,
                EpisodePlayerUiEvent.OnTranscriptClose,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN an episode to become finished or not WHEN mapping THEN it is marked as that`() {
        // Given
        val events = listOf(true, false).map { isFinished ->
            EpisodePlayerEvent.SetFinished(
                episodeNumber = 3,
                isFinished = isFinished,
            )
        }

        // When
        val mapped = events.map(::map)

        // Then
        assertEquals(
            listOf<EpisodePlayerUiEvent?>(
                EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 3,
                    isFinished = true,
                ),
                EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 3,
                    isFinished = false,
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a language the app does not have WHEN mapping its choice THEN there is no event`() {
        // Given
        val event = EpisodePlayerEvent.SelectLanguage("fr")

        // When
        val mapped = map(event)

        // Then
        assertNull(mapped)
    }

    @Test
    fun `GIVEN a loaded episode WHEN mapping its copied links THEN reports the clipboard from the share button`() {
        // Given
        val events = listOf(true, false).map(EpisodePlayerEvent::LinkCopied)

        // When
        val mapped = events.map(::map)

        // Then
        assertEquals(
            listOf(true, false).map<Boolean, EpisodePlayerUiEvent?> { hasStartTime ->
                EpisodePlayerUiEvent.OnLinkShare(
                    bookId = BookId.GEN,
                    episodeNumber = 2,
                    method = EpisodeLinkShareMethod.CLIPBOARD,
                    source = EpisodeLinkShareSource.SHARE_BUTTON,
                    hasStartTime = hasStartTime,
                )
            },
            mapped,
        )
    }

    @Test
    fun `GIVEN no loaded episode WHEN mapping a copied link THEN there is no event`() {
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
        val mapped = states.mapNotNull { state ->
            mapper.mapEventOrNull(
                event = EpisodePlayerEvent.LinkCopied(hasStartTime = true),
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), mapped)
    }

    private fun map(event: EpisodePlayerEvent): EpisodePlayerUiEvent? = mapper.mapEventOrNull(
        event = event,
        state = loaded,
    )
}
