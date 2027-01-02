package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadItemUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadsUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class EpisodeSeriesMapperTest {
    private val mapper = EpisodesMapper()
    private val row = EpisodeRowUiModel(
        number = 1,
        title = "The creation",
        thumbnailUrl = "https://example.com/1.webp",
        firstChapter = 1,
        lastChapter = 2,
        durationMinutes = 12,
        progressPercent = 60,
        isFinished = false,
        isLocked = true,
        playback = EpisodeRowPlayback.PAUSED,
        download = EpisodeRowDownload.NotDownloaded,
    )
    private val mappedRow = EpisodeState(
        number = 1,
        title = "The creation",
        imageUrl = "https://example.com/1.webp",
        firstChapter = 1,
        lastChapter = 2,
        minutes = 12,
        percent = 60,
        isFinished = false,
        isLocked = true,
        playback = EpisodeRowPlayback.PAUSED,
        download = EpisodeDownloadStatus.None,
        downloadPercent = 0,
    )
    private val series = EpisodeSeriesUiState.Loaded(
        bookId = BookId.GEN,
        bookName = "Genesis",
        coverUrl = "https://example.com/gen.webp",
        areCoverAnimationsEnabled = true,
        listenedCount = 3,
        episodeCount = 4,
        percent = 75,
        isCompleted = false,
        pendingCelebrationEpisodeCount = null,
        continueAction = null,
        parts = emptyList(),
        downloads = null,
    )

    @Test
    fun `GIVEN the states without a series WHEN mapping them THEN each has its content and nothing loaded`() {
        // Given
        val states = listOf(
            EpisodeSeriesUiState.Loading,
            EpisodeSeriesUiState.NotPublished,
            EpisodeSeriesUiState.Failed(
                isAppCheckRejected = false,
                cause = null,
            ),
            EpisodeSeriesUiState.Failed(
                isAppCheckRejected = true,
                cause = null,
            ),
        )

        // When
        val mapped = states.map(mapper::mapSeries)

        // Then
        assertEquals(
            listOf(
                EpisodesContent.Loading,
                EpisodesContent.NotPublished,
                EpisodesContent.Failed,
                EpisodesContent.Refused,
            ).map { content ->
                SeriesState(
                    content = content,
                    loaded = null,
                    failureCause = null,
                )
            },
            mapped,
        )
    }

    @Test
    fun `GIVEN a loaded series WHEN mapping it THEN keeps what the app shows`() {
        // Given
        val state = series.copy(
            pendingCelebrationEpisodeCount = 4,
            continueAction = SeriesContinueUiModel(
                episodeNumber = 1,
                kind = ContinueEpisodeKind.LISTEN_AGAIN,
            ),
            parts = listOf(
                EpisodePartUiModel(
                    title = EpisodePartTitleModel.Introduction,
                    rows = listOf(row),
                ),
            ),
        )

        // When
        val mapped = mapper.mapSeries(state)

        // Then
        assertEquals(
            SeriesState(
                content = EpisodesContent.Loaded,
                loaded = LoadedSeriesState(
                    bookId = "GEN",
                    name = "Genesis",
                    imageUrl = "https://example.com/gen.webp",
                    areCoverAnimationsEnabled = true,
                    finishedCount = 3,
                    episodeCount = 4,
                    percent = 75,
                    isFinished = false,
                    celebratedCount = 4,
                    continueAction = ContinueActionState(
                        episodeNumber = 1,
                        kind = ContinueEpisodeKind.LISTEN_AGAIN,
                    ),
                    parts = listOf(
                        SeriesPartState(
                            isIntroduction = true,
                            title = null,
                            episodes = listOf(mappedRow),
                        ),
                    ),
                    downloads = null,
                ),
                failureCause = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a series with nothing to continue or celebrate WHEN mapping it THEN says neither`() {
        // Given
        val state = series

        // When
        val loaded = mapper.mapSeries(state).loaded

        // Then
        assertNull(loaded?.continueAction)
        assertNull(loaded?.celebratedCount)
        assertEquals(emptyList(), loaded?.parts)
    }

    @Test
    fun `GIVEN every kind of part WHEN mapping the series THEN only a named one has a title`() {
        // Given
        val state = series.copy(
            parts = listOf(
                EpisodePartTitleModel.Introduction,
                EpisodePartTitleModel.Named("The beginnings"),
                EpisodePartTitleModel.Range(
                    firstEpisode = 2,
                    lastEpisode = 4,
                ),
            ).map { title ->
                EpisodePartUiModel(
                    title = title,
                    rows = emptyList(),
                )
            },
        )

        // When
        val parts = mapper.mapSeries(state).loaded?.parts

        // Then
        assertEquals(
            listOf(
                SeriesPartState(
                    isIntroduction = true,
                    title = null,
                    episodes = emptyList(),
                ),
                SeriesPartState(
                    isIntroduction = false,
                    title = "The beginnings",
                    episodes = emptyList(),
                ),
                SeriesPartState(
                    isIntroduction = false,
                    title = null,
                    episodes = emptyList(),
                ),
            ),
            parts,
        )
    }

    @Test
    fun `GIVEN every download WHEN mapping its episode THEN has its status and a percent only while downloading`() {
        // Given
        val state = series.copy(
            parts = listOf(
                EpisodePartUiModel(
                    title = EpisodePartTitleModel.Introduction,
                    rows = listOf(
                        EpisodeRowDownload.Hidden,
                        EpisodeRowDownload.NotDownloaded,
                        EpisodeRowDownload.Downloading(percent = 30),
                        EpisodeRowDownload.Downloaded,
                    ).map { download -> row.copy(download = download) },
                ),
            ),
        )

        // When
        val downloads = mapper
            .mapSeries(state)
            .loaded
            ?.parts
            ?.single()
            ?.episodes
            ?.map { episode -> episode.download to episode.downloadPercent }

        // Then
        assertEquals(
            listOf(
                EpisodeDownloadStatus.Unavailable to 0,
                EpisodeDownloadStatus.None to 0,
                EpisodeDownloadStatus.Downloading to 30,
                EpisodeDownloadStatus.Downloaded to 0,
            ),
            downloads,
        )
    }

    @Test
    fun `GIVEN downloads of several series WHEN mapping the series THEN lists each with its language and size`() {
        // Given
        val state = series.copy(
            downloads = EpisodeDownloadsUiModel(
                items = listOf(
                    EpisodeDownloadItemUiModel(
                        bookId = BookId.GEN,
                        bookName = "Genesis",
                        episodeNumber = 1,
                        language = Language.ENGLISH,
                        sizeBytes = 1_000,
                    ),
                    EpisodeDownloadItemUiModel(
                        bookId = BookId.EXO,
                        bookName = "Exodus",
                        episodeNumber = 3,
                        language = Language.PORTUGUESE_BRAZIL,
                        sizeBytes = 3_000_000_000,
                    ),
                ),
                totalBytes = 3_000_001_000,
            ),
        )

        // When
        val downloads = mapper.mapSeries(state).loaded?.downloads

        // Then
        assertEquals(
            EpisodeDownloadsState(
                episodes = listOf(
                    DownloadedEpisodeState(
                        bookId = "GEN",
                        bookName = "Genesis",
                        episodeNumber = 1,
                        language = "en",
                        bytes = 1_000,
                    ),
                    DownloadedEpisodeState(
                        bookId = "EXO",
                        bookName = "Exodus",
                        episodeNumber = 3,
                        language = "pt-BR",
                        bytes = 3_000_000_000,
                    ),
                ),
                totalBytes = 3_000_001_000,
            ),
            downloads,
        )
    }

    @Test
    fun `GIVEN no episode downloaded WHEN mapping the series THEN the list is empty`() {
        // Given
        val state = series.copy(
            downloads = EpisodeDownloadsUiModel(
                items = emptyList(),
                totalBytes = 0,
            ),
        )

        // When
        val downloads = mapper.mapSeries(state).loaded?.downloads

        // Then
        assertEquals(
            EpisodeDownloadsState(
                episodes = emptyList(),
                totalBytes = 0,
            ),
            downloads,
        )
    }

    @Test
    fun `GIVEN a platform that keeps no downloads WHEN mapping the series THEN has no list of them`() {
        // Given
        val state = series.copy(downloads = null)

        // When
        val loaded = mapper.mapSeries(state).loaded

        // Then
        assertNotNull(loaded)
        assertNull(loaded.downloads)
    }

    @Test
    fun `GIVEN a listed download in each language WHEN mapping its delete THEN deletes that one`() {
        // Given
        val events = listOf("en", "pt-BR", "es").map { tag ->
            SeriesEvent.DeleteListedDownload(
                bookId = BookId.EXO,
                episodeNumber = 3,
                language = tag,
            )
        }

        // When
        val mapped = events.map(mapper::mapSeriesEventOrNull)

        // Then
        assertEquals(
            listOf(Language.ENGLISH, Language.PORTUGUESE_BRAZIL, Language.SPANISH).map { language ->
                EpisodeSeriesUiEvent.OnDeleteListedDownloadClick(
                    bookId = BookId.EXO,
                    episodeNumber = 3,
                    language = language,
                )
            },
            mapped,
        )
    }

    @Test
    fun `GIVEN a language the app does not have WHEN mapping the delete of a listed download THEN is nothing`() {
        // Given
        val event = SeriesEvent.DeleteListedDownload(
            bookId = BookId.EXO,
            episodeNumber = 3,
            language = "fr",
        )

        // When
        val mapped = mapper.mapSeriesEventOrNull(event)

        // Then
        assertNull(mapped)
    }

    @Test
    fun `GIVEN an episode to become finished WHEN mapping the event THEN it is marked as listened`() {
        // Given
        val event = SeriesEvent.SetFinished(
            episodeNumber = 2,
            isFinished = true,
        )

        // When
        val mapped = mapper.mapSeriesEventOrNull(event)

        // Then
        assertEquals(
            EpisodeSeriesUiEvent.OnListenedToggle(
                episodeNumber = 2,
                isListened = true,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN an episode to become not finished WHEN mapping the event THEN it is marked as not listened`() {
        // Given
        val event = SeriesEvent.SetFinished(
            episodeNumber = 2,
            isFinished = false,
        )

        // When
        val mapped = mapper.mapSeriesEventOrNull(event)

        // Then
        assertEquals(
            EpisodeSeriesUiEvent.OnListenedToggle(
                episodeNumber = 2,
                isListened = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN every other event of the series WHEN mapping THEN each becomes the shared one`() {
        // Given
        val events = listOf(
            SeriesEvent.OpenEpisode(2),
            SeriesEvent.Continue,
            SeriesEvent.Download(2),
            SeriesEvent.CancelDownload(3),
            SeriesEvent.DeleteDownload(4),
            SeriesEvent.DeleteAllDownloads,
            SeriesEvent.OpenDownloads,
            SeriesEvent.Celebrated(5),
            SeriesEvent.Retry,
            SeriesEvent.Back,
        )

        // When
        val mapped = events.map(mapper::mapSeriesEventOrNull)

        // Then
        assertEquals(
            listOf(
                EpisodeSeriesUiEvent.OnEpisodeClick(2),
                EpisodeSeriesUiEvent.OnContinueClick,
                EpisodeSeriesUiEvent.OnDownloadClick(2),
                EpisodeSeriesUiEvent.OnCancelDownloadClick(3),
                EpisodeSeriesUiEvent.OnDeleteDownloadClick(4),
                EpisodeSeriesUiEvent.OnDeleteAllDownloadsClick,
                EpisodeSeriesUiEvent.OnManageDownloadsClick,
                EpisodeSeriesUiEvent.OnSeriesCompletedShown(5),
                EpisodeSeriesUiEvent.OnRetryClick,
                EpisodeSeriesUiEvent.OnBackClick,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN every action of the series WHEN mapping THEN says what failed and if the storage is full`() {
        // Given
        val actions = listOf(
            EpisodeSeriesUiAction.ShowPlaybackFailure,
            EpisodeSeriesUiAction.ShowDownloadFailure(isNoStorage = true),
            EpisodeSeriesUiAction.ShowDownloadFailure(isNoStorage = false),
        )

        // When
        val notices = actions.map(mapper::mapSeriesAction)

        // Then
        assertEquals(
            listOf(
                EpisodeNotice.PlaybackFailed,
                EpisodeNotice.DownloadFailed(isStorageFull = true),
                EpisodeNotice.DownloadFailed(isStorageFull = false),
            ),
            notices,
        )
    }

    @Test
    fun `GIVEN a series the connection failed WHEN mapping it THEN names the cause`() {
        // Given
        val state = EpisodeSeriesUiState.Failed(
            isAppCheckRejected = false,
            cause = ConnectionFailureCause.OFFLINE,
        )

        // When
        val failureCause = mapper.mapSeries(state).failureCause

        // Then
        assertEquals(ConnectionCause.Offline, failureCause)
    }
}
