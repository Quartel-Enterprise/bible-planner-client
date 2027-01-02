package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchEpisodeUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesProContinuationUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import com.quare.bibleplanner.windows.bridge.screen.books.ReferenceNoticeState
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import com.quare.bibleplanner.windows.bridge.screen.search.SearchCorrectionState
import com.quare.bibleplanner.windows.bridge.screen.search.SearchSuggestionState
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodesTabMapperTest {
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
    private val genesis = EpisodeBookUiModel(
        bookId = BookId.GEN,
        name = "Genesis",
        coverUrl = "https://example.com/gen.webp",
        listenedCount = 1,
        episodeCount = 4,
        percent = 25,
        isCompleted = false,
        isComingSoon = false,
        unstartedAccess = null,
    )
    private val genesisCard = SeriesCardState(
        bookId = "GEN",
        name = "Genesis",
        imageUrl = "https://example.com/gen.webp",
        finishedCount = 1,
        episodeCount = 4,
        percent = 25,
        isFinished = false,
        isComingSoon = false,
        unstartedAccess = null,
    )
    private val obadiah = EpisodeBookUiModel(
        bookId = BookId.OBA,
        name = "Obadiah",
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 0,
        percent = 0,
        isCompleted = false,
        isComingSoon = true,
        unstartedAccess = null,
    )
    private val obadiahCard = SeriesCardState(
        bookId = "OBA",
        name = "Obadiah",
        imageUrl = null,
        finishedCount = 0,
        episodeCount = 0,
        percent = 0,
        isFinished = false,
        isComingSoon = true,
        unstartedAccess = null,
    )
    private val jonah = SearchSuggestionModel(
        id = BookId.JON,
        name = "Jonah",
    )
    private val correction = SearchCorrectionModel(
        shownName = "Genesis",
        typedQuery = "genese",
        suggestions = listOf(
            SearchSuggestionModel(
                id = BookId.JOB,
                name = "Job",
            ),
            jonah,
        ),
    )
    private val loadedTab = EpisodesUiState.Loaded(
        searchQuery = "",
        continueListening = null,
        groups = emptyList(),
        searchEpisodes = emptyList(),
        searchNotice = null,
        searchCorrection = null,
        isSearchEmpty = false,
        isFilterEmpty = false,
        sortOrder = null,
        sortedBooks = emptyList(),
        isSortMenuVisible = false,
        filterOptions = emptyList(),
        isFilterMenuVisible = false,
        hasFailedSeries = false,
        areCoverAnimationsEnabled = false,
        voiceSearch = BookVoiceSearchState.Hidden,
        microphonePicker = null,
    )

    @Test
    fun `GIVEN a tab still loading WHEN mapping it THEN it is Loading with nothing loaded`() {
        // Given
        val state = EpisodesUiState.Loading

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            EpisodesState(
                content = EpisodesContent.Loading,
                loaded = null,
                failureCause = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a tab that failed WHEN mapping it THEN it is Failed with nothing loaded`() {
        // Given
        val state = EpisodesUiState.Failed(
            isAppCheckRejected = false,
            cause = null,
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            EpisodesState(
                content = EpisodesContent.Failed,
                loaded = null,
                failureCause = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a tab App Check rejected WHEN mapping it THEN it is Refused with nothing loaded`() {
        // Given
        val state = EpisodesUiState.Failed(
            isAppCheckRejected = true,
            cause = null,
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            EpisodesState(
                content = EpisodesContent.Refused,
                loaded = null,
                failureCause = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a loaded tab WHEN mapping it THEN keeps what the app shows`() {
        // Given
        val state = loadedTab.copy(
            searchQuery = "genese 99",
            searchCorrection = correction,
            searchNotice = BookReferenceNoticeModel.ChapterNotFound(
                bookName = "Genesis",
                chapterNumber = 99,
                chapterCount = 50,
            ),
            continueListening = EpisodesContinueUiModel(
                bookId = BookId.GEN,
                bookName = "Genesis",
                episodeNumber = 2,
                title = "The fall",
                thumbnailUrl = "https://example.com/2.webp",
                progressPercent = 40,
                durationMinutes = 12,
                kind = ContinueEpisodeKind.CONTINUE,
                reason = EpisodeSuggestionReason.CONTINUE,
                isTabIntroduced = true,
                isFree = false,
                isLocked = true,
                isFinished = false,
                proContinuation = EpisodesProContinuationUiModel(
                    bookId = BookId.EXO,
                    bookName = "Exodus",
                    episodeNumber = 1,
                    title = "An enslaved people",
                ),
            ),
            searchEpisodes = listOf(
                EpisodeSearchEpisodeUiModel(
                    bookId = BookId.GEN,
                    bookName = "Genesis",
                    row = row,
                ),
            ),
            groups = listOf(
                EpisodeBookGroupUiModel(
                    group = BookGroup.Pentateuch,
                    books = listOf(genesis),
                ),
            ),
            hasFailedSeries = true,
            areCoverAnimationsEnabled = true,
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            EpisodesState(
                content = EpisodesContent.Loaded,
                loaded = LoadedEpisodesState(
                    searchQuery = "genese 99",
                    searchCorrection = SearchCorrectionState(
                        shownName = "Genesis",
                        typedQuery = "genese",
                        suggestions = listOf(
                            SearchSuggestionState(
                                id = "JOB",
                                name = "Job",
                            ),
                            SearchSuggestionState(
                                id = "JON",
                                name = "Jonah",
                            ),
                        ),
                    ),
                    referenceNotice = ReferenceNoticeState(
                        bookName = "Genesis",
                        chapterNumber = 99,
                        verseNumber = null,
                        count = 50,
                    ),
                    continueListening = ContinueEpisodeState(
                        bookName = "Genesis",
                        episodeNumber = 2,
                        title = "The fall",
                        imageUrl = "https://example.com/2.webp",
                        percent = 40,
                        kind = ContinueEpisodeKind.CONTINUE,
                        isLocked = true,
                        minutes = 12,
                        reason = EpisodeSuggestionReason.CONTINUE,
                        isTabIntroduced = true,
                        isFree = false,
                        proContinuation = ProContinuationState(
                            bookName = "Exodus",
                            episodeNumber = 1,
                            title = "An enslaved people",
                        ),
                    ),
                    episodes = listOf(
                        FoundEpisodeState(
                            bookId = "GEN",
                            bookName = "Genesis",
                            episode = mappedRow,
                        ),
                    ),
                    groups = listOf(
                        SeriesGroupState(
                            key = "pentateuch",
                            series = listOf(genesisCard),
                        ),
                    ),
                    sortedSeries = emptyList(),
                    filters = emptyList(),
                    sortOrder = null,
                    hasFailedSeries = true,
                    areCoverAnimationsEnabled = true,
                ),
                failureCause = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a loaded tab with nothing optional WHEN mapping it THEN leaves it all out`() {
        // Given
        val state = loadedTab

        // When
        val loaded = mapper.mapState(state).loaded

        // Then
        assertEquals(
            LoadedEpisodesState(
                searchQuery = "",
                searchCorrection = null,
                referenceNotice = null,
                continueListening = null,
                episodes = emptyList(),
                groups = emptyList(),
                sortedSeries = emptyList(),
                filters = emptyList(),
                sortOrder = null,
                hasFailedSeries = false,
                areCoverAnimationsEnabled = false,
            ),
            loaded,
        )
    }

    @Test
    fun `GIVEN series sorted by name WHEN mapping the tab THEN lists them with their order`() {
        // Given
        val state = loadedTab.copy(
            sortOrder = NameSortOrder.AlphabeticalDescending,
            sortedBooks = listOf(
                obadiah,
                genesis,
            ),
        )

        // When
        val loaded = mapper.mapState(state).loaded

        // Then
        assertEquals(NameSortOrder.AlphabeticalDescending, loaded?.sortOrder)
        assertEquals(listOf(obadiahCard, genesisCard), loaded?.sortedSeries)
    }

    @Test
    fun `GIVEN some filters on WHEN mapping the tab THEN lists only those`() {
        // Given
        val selected = listOf(EpisodeFilterType.OldTestament, EpisodeFilterType.Downloaded)
        val state = loadedTab.copy(
            filterOptions = EpisodeFilterType.entries.map { type ->
                FilterOptionModel(
                    type = type,
                    isSelected = type in selected,
                )
            },
        )

        // When
        val loaded = mapper.mapState(state).loaded

        // Then
        assertEquals(selected, loaded?.filters)
    }

    @Test
    fun `GIVEN a suggestion the state offers WHEN mapping its event THEN clicks that very suggestion`() {
        // Given
        val state = loadedTab.copy(searchCorrection = correction)

        // When
        val event = mapper.mapEventOrNull(
            event = EpisodesEvent.SelectSuggestion(BookId.JON),
            state = state,
        )

        // Then
        assertEquals(EpisodesUiEvent.OnSearchSuggestionClick(jonah), event)
    }

    @Test
    fun `GIVEN states without the suggestion WHEN mapping its event THEN there is nothing to click`() {
        // Given
        val states = listOf(
            EpisodesUiState.Loading,
            EpisodesUiState.Failed(
                isAppCheckRejected = false,
                cause = null,
            ),
            loadedTab,
            loadedTab.copy(searchCorrection = correction),
        )

        // When
        val events = states.mapNotNull { state ->
            mapper.mapEventOrNull(
                event = EpisodesEvent.SelectSuggestion(BookId.GEN),
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN every other event of the tab WHEN mapping THEN each becomes the shared one`() {
        // Given
        val events = listOf(
            EpisodesEvent.Search("gen"),
            EpisodesEvent.SubmitSearch,
            EpisodesEvent.OpenEpisode(
                bookId = BookId.GEN,
                episodeNumber = 2,
            ),
            EpisodesEvent.OpenSeries(BookId.GEN),
            EpisodesEvent.Continue,
            EpisodesEvent.ContinueWithPro,
            EpisodesEvent.Retry,
            EpisodesEvent.OpenFilters,
            EpisodesEvent.DismissFilters,
            EpisodesEvent.ToggleFilter(EpisodeFilterType.InProgress),
            EpisodesEvent.OpenSort,
            EpisodesEvent.DismissSort,
            EpisodesEvent.SelectSortOrder(NameSortOrder.AlphabeticalAscending),
        )

        // When
        val mapped = events.map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = loadedTab,
            )
        }

        // Then
        assertEquals(
            listOf<EpisodesUiEvent?>(
                EpisodesUiEvent.OnSearchQueryChange("gen"),
                EpisodesUiEvent.OnSearchSubmit,
                EpisodesUiEvent.OnSearchEpisodeClick(
                    bookId = BookId.GEN,
                    episodeNumber = 2,
                ),
                EpisodesUiEvent.OnBookClick(
                    bookId = BookId.GEN,
                    openBookId = null,
                ),
                EpisodesUiEvent.OnContinueClick,
                EpisodesUiEvent.OnProContinuationClick,
                EpisodesUiEvent.OnRetryClick,
                EpisodesUiEvent.OnToggleFilterMenu,
                EpisodesUiEvent.OnDismissFilterMenu,
                EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.InProgress),
                EpisodesUiEvent.OnToggleSortMenu,
                EpisodesUiEvent.OnDismissSortMenu,
                EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN every action of the tab WHEN mapping THEN only the playback failure is said`() {
        // Given
        val actions = listOf(
            EpisodesUiAction.ShowPlaybackFailure,
            EpisodesUiAction.StartVoiceRecognition(
                languageTag = "en",
                microphoneId = null,
            ),
            EpisodesUiAction.StopVoiceRecognition,
            EpisodesUiAction.OpenMicrophoneSettings,
        )

        // When
        val notices = actions.map(mapper::mapActionOrNull)

        // Then
        assertEquals(listOf(EpisodeNotice.PlaybackFailed, null, null, null), notices)
    }

    @Test
    fun `GIVEN a tab the connection failed WHEN mapping it THEN names the cause`() {
        // Given
        val state = EpisodesUiState.Failed(
            isAppCheckRejected = false,
            cause = ConnectionFailureCause.OFFLINE,
        )

        // When
        val failureCause = mapper.mapState(state).failureCause

        // Then
        assertEquals(ConnectionCause.Offline, failureCause)
    }
}
