package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookAccess
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.books.ReferenceNoticeState
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import com.quare.bibleplanner.windows.bridge.screen.search.SearchCorrectionState
import com.quare.bibleplanner.windows.bridge.screen.search.SearchSuggestionState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodesStateTest {
    @Test
    fun `GIVEN a loaded Episodes tab WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = EpisodesState(
            content = EpisodesContent.Loaded,
            loaded = LoadedEpisodesState(
                searchQuery = "genese 1",
                searchCorrection = SearchCorrectionState(
                    shownName = "Genesis",
                    typedQuery = "genese",
                    suggestions = listOf(
                        SearchSuggestionState(
                            id = "JOB",
                            name = "Job",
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
                        episode = EpisodeState(
                            number = 1,
                            title = "The creation",
                            imageUrl = null,
                            firstChapter = 1,
                            lastChapter = 2,
                            minutes = 12,
                            percent = 100,
                            isFinished = true,
                            isLocked = false,
                            playback = EpisodeRowPlayback.PAUSED,
                            download = EpisodeDownloadStatus.Downloading,
                            downloadPercent = 30,
                        ),
                    ),
                ),
                groups = listOf(
                    SeriesGroupState(
                        key = "pentateuch",
                        series = listOf(
                            SeriesCardState(
                                bookId = "GEN",
                                name = "Genesis",
                                imageUrl = "https://example.com/gen.webp",
                                finishedCount = 1,
                                episodeCount = 4,
                                percent = 25,
                                isFinished = false,
                                isComingSoon = false,
                                unstartedAccess = null,
                            ),
                        ),
                    ),
                ),
                sortedSeries = listOf(
                    SeriesCardState(
                        bookId = "OBA",
                        name = "Obadiah",
                        imageUrl = null,
                        finishedCount = 0,
                        episodeCount = 0,
                        percent = 0,
                        isFinished = false,
                        isComingSoon = true,
                        unstartedAccess = EpisodeBookAccess.FREE_INTRODUCTION,
                    ),
                ),
                filters = listOf(EpisodeFilterType.OldTestament, EpisodeFilterType.Downloaded),
                sortOrder = NameSortOrder.AlphabeticalDescending,
                hasFailedSeries = true,
                areCoverAnimationsEnabled = true,
            ),
            failureCause = ConnectionCause.Unconfirmed,
        )

        // When
        val json = Json.encodeToString(EpisodesState.serializer(), state)

        // Then
        assertEquals(readContractLines("episodes-state.json").single(), json)
    }
}
