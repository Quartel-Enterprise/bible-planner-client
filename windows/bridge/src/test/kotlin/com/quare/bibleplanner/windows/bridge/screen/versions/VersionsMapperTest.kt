package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.model.VersionModel
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionGroupUiModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
import com.quare.bibleplanner.feature.bibleversion.presentation.model.PendingBibleUpdateItem
import com.quare.bibleplanner.feature.bibleversion.presentation.model.PendingBibleUpdatesUiEvent
import com.quare.bibleplanner.feature.deleteversion.presentation.model.DeleteVersionUiEvent
import com.quare.bibleplanner.feature.deleteversion.presentation.model.DeleteVersionUiState
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import com.quare.bibleplanner.windows.bridge.screen.search.SearchCorrectionState
import com.quare.bibleplanner.windows.bridge.screen.search.SearchSuggestionState
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VersionsMapperTest {
    private val mapper = VersionsMapper()
    private val nvi = BibleModel(
        version = VersionModel(
            id = "NVI",
            name = "A version",
            version = "1.0",
            language = Language.PORTUGUESE_BRAZIL,
            chapters = 1189,
            size = 4_300_000,
        ),
        downloadedChapters = 1189,
        downloadStatus = DownloadStatusModel.Downloaded,
        isSelected = true,
        isWaitingForDownload = false,
        hasPendingUpdate = true,
    )
    private val naa = BibleModel(
        version = VersionModel(
            id = "NAA",
            name = "Another version",
            version = "1.0",
            language = Language.PORTUGUESE_BRAZIL,
            chapters = 1189,
            size = null,
        ),
        downloadedChapters = 297,
        downloadStatus = DownloadStatusModel.InProgress.Downloading(progress = 0.25f),
        isSelected = false,
        isWaitingForDownload = true,
        hasPendingUpdate = false,
    )
    private val nviState = VersionState(
        id = "NVI",
        name = "A version",
        isSelected = true,
        isWaitingForDownload = false,
        hasPendingUpdate = true,
        download = DownloadState(
            status = DownloadStatus.Downloaded,
            progress = 0f,
            progressText = "",
        ),
        sizeInBytes = 4_300_000,
    )
    private val naaState = VersionState(
        id = "NAA",
        name = "Another version",
        isSelected = false,
        isWaitingForDownload = true,
        hasPendingUpdate = false,
        download = DownloadState(
            status = DownloadStatus.Downloading,
            progress = 0.25f,
            progressText = "25",
        ),
        sizeInBytes = null,
    )
    private val syncEvents = listOf(
        VersionsEvent.SetSync(isOn = true),
        VersionsEvent.SetSync(isOn = false),
    )
    private val naaSuggestion = SearchSuggestionModel(
        id = "NAA",
        name = "Nova Almeida",
    )
    private val correction = SearchCorrectionModel(
        shownName = "NVI",
        typedQuery = "nvj",
        suggestions = listOf(
            SearchSuggestionModel(
                id = "NVT",
                name = "Nova Transformadora",
            ),
            naaSuggestion,
        ),
    )

    @Test
    fun `GIVEN versions that load and that failed WHEN mapping the state THEN only the status tells them apart`() {
        // Given
        val states = listOf(BibleVersionsUiState.Loading, BibleVersionsUiState.Error(cause = null))

        // When
        val versionsStates = states.map(mapper::mapState)

        // Then
        assertEquals(
            listOf(VersionsStatus.Loading, VersionsStatus.Failed).map { status ->
                VersionsState(
                    status = status,
                    groups = emptyList(),
                    searchQuery = "",
                    searchCorrection = null,
                    filters = emptyList(),
                    isSyncOn = false,
                    failureCause = null,
                )
            },
            versionsStates,
        )
    }

    @Test
    fun `GIVEN loaded versions WHEN mapping the state THEN gets the groups in order by their locale tag`() {
        // Given
        val state = success(
            groups = listOf(
                BibleVersionGroupUiModel(
                    language = Language.SPANISH,
                    versions = emptyList(),
                ),
                BibleVersionGroupUiModel(
                    language = Language.PORTUGUESE_BRAZIL,
                    versions = listOf(nvi, naa),
                ),
                BibleVersionGroupUiModel(
                    language = Language.ENGLISH,
                    versions = emptyList(),
                ),
            ),
            searchQuery = "n",
        )

        // When
        val versionsState = mapper.mapState(state)

        // Then
        assertEquals(
            VersionsState(
                status = VersionsStatus.Loaded,
                groups = listOf(
                    VersionGroupState(
                        language = "es",
                        versions = emptyList(),
                    ),
                    VersionGroupState(
                        language = "pt-BR",
                        versions = listOf(nviState, naaState),
                    ),
                    VersionGroupState(
                        language = "en",
                        versions = emptyList(),
                    ),
                ),
                searchQuery = "n",
                searchCorrection = null,
                filters = emptyList(),
                isSyncOn = true,
                failureCause = null,
            ),
            versionsState,
        )
    }

    @Test
    fun `GIVEN the filters WHEN mapping the state THEN the one of the downloaded versions has no language`() {
        // Given
        val state = success(
            filterOptions = listOf(
                FilterOptionModel(
                    type = BibleVersionFilterType.Downloaded,
                    isSelected = true,
                ),
                FilterOptionModel(
                    type = BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL),
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = BibleVersionFilterType.ByLanguage(Language.ENGLISH),
                    isSelected = true,
                ),
            ),
        )

        // When
        val filters = mapper.mapState(state).filters

        // Then
        assertEquals(
            listOf(
                VersionFilterState(
                    language = null,
                    isSelected = true,
                ),
                VersionFilterState(
                    language = "pt-BR",
                    isSelected = false,
                ),
                VersionFilterState(
                    language = "en",
                    isSelected = true,
                ),
            ),
            filters,
        )
    }

    @Test
    fun `GIVEN a corrected search WHEN mapping the state THEN the suggestions go by the id of their version`() {
        // Given
        val state = success(searchCorrection = correction)

        // When
        val searchCorrection = mapper.mapState(state).searchCorrection

        // Then
        assertEquals(
            SearchCorrectionState(
                shownName = "NVI",
                typedQuery = "nvj",
                suggestions = listOf(
                    SearchSuggestionState(
                        id = "NVT",
                        name = "Nova Transformadora",
                    ),
                    SearchSuggestionState(
                        id = "NAA",
                        name = "Nova Almeida",
                    ),
                ),
            ),
            searchCorrection,
        )
    }

    @Test
    fun `GIVEN a suggestion of the correction WHEN selecting it THEN sends that suggestion`() {
        // Given
        val state = success(searchCorrection = correction)

        // When
        val event = mapper.mapEventOrNull(
            event = VersionsEvent.SelectSuggestion("NAA"),
            state = state,
        )

        // Then
        assertEquals(BibleVersionUiEvent.OnSearchSuggestionClick(naaSuggestion), event)
    }

    @Test
    fun `GIVEN states without the suggestion WHEN selecting it THEN there is no event`() {
        // Given
        val states = listOf(
            success(searchCorrection = correction.copy(suggestions = emptyList())),
            success(searchCorrection = null),
            BibleVersionsUiState.Loading,
            BibleVersionsUiState.Error(cause = null),
        )

        // When
        val events = states.mapNotNull { state ->
            mapper.mapEventOrNull(
                event = VersionsEvent.SelectSuggestion("NAA"),
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN no language and known tags WHEN toggling the filter THEN gets the downloaded one and each language`() {
        // Given
        val tags = listOf(null, "en", "pt-BR", "es")

        // When
        val events = tags.map { tag ->
            mapper.mapEventOrNull(
                event = VersionsEvent.ToggleFilter(tag),
                state = success(),
            )
        }

        // Then
        assertEquals(
            listOf<BibleVersionUiEvent?>(
                BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded),
                BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.ENGLISH)),
                BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL)),
                BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.SPANISH)),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN tags of no language of the app WHEN toggling the filter THEN there is no event`() {
        // Given
        val tags = listOf("fr", "")

        // When
        val events = tags.mapNotNull { tag ->
            mapper.mapEventOrNull(
                event = VersionsEvent.ToggleFilter(tag),
                state = success(),
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the events without a lookup WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val versionsEvents = listOf(
            VersionsEvent.Select("NVI"),
            VersionsEvent.Download("NVI"),
            VersionsEvent.Pause("NVI"),
            VersionsEvent.Resume("NVI"),
            VersionsEvent.Update("NVI"),
            VersionsEvent.Delete("NVI"),
            VersionsEvent.Search("nv"),
            VersionsEvent.OpenFilters,
            VersionsEvent.DismissFilters,
            VersionsEvent.ClearFilters,
            VersionsEvent.Retry,
            VersionsEvent.Back,
        )

        // When
        val events = versionsEvents.map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = success(),
            )
        }

        // Then
        assertEquals(
            listOf<BibleVersionUiEvent?>(
                BibleVersionUiEvent.OnSelect("NVI"),
                BibleVersionUiEvent.OnDownload("NVI"),
                BibleVersionUiEvent.OnPause("NVI"),
                BibleVersionUiEvent.OnResume("NVI"),
                BibleVersionUiEvent.OnUpdate("NVI"),
                BibleVersionUiEvent.OnDelete("NVI"),
                BibleVersionUiEvent.OnSearchQueryChange("nv"),
                BibleVersionUiEvent.OnToggleFilterMenu,
                BibleVersionUiEvent.OnDismissFilterMenu,
                BibleVersionUiEvent.OnClearFiltersClick,
                BibleVersionUiEvent.TryToDownloadBibleVersionsAgain,
                BibleVersionUiEvent.OnDismiss,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN the sync saved on and off WHEN mapping the state THEN it is on only while logged in`() {
        // Given
        val states = listOf(
            true to true,
            true to false,
            false to true,
            false to false,
        ).map { (isLoggedIn, isSyncEnabled) ->
            success(
                isSyncEnabled = isSyncEnabled,
                isLoggedIn = isLoggedIn,
            )
        }

        // When
        val syncs = states.map { state -> mapper.mapState(state).isSyncOn }

        // Then
        assertEquals(listOf(true, false, false, false), syncs)
    }

    @Test
    fun `GIVEN someone logged in WHEN switching the sync THEN sends the new value`() {
        // Given
        val state = success(isLoggedIn = true)

        // When
        val events = syncEvents.map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<BibleVersionUiEvent?>(
                BibleVersionUiEvent.SyncToggleClicked(isNewValueOn = true),
                BibleVersionUiEvent.SyncToggleClicked(isNewValueOn = false),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN nobody logged in WHEN switching the sync THEN asks to log in`() {
        // Given
        val state = success(isLoggedIn = false)

        // When
        val events = syncEvents.map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<BibleVersionUiEvent?>(
                BibleVersionUiEvent.SyncToggleBlockedClicked,
                BibleVersionUiEvent.SyncToggleBlockedClicked,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN versions that load and that failed WHEN switching the sync THEN there is no event`() {
        // Given
        val states = listOf(BibleVersionsUiState.Loading, BibleVersionsUiState.Error(cause = null))

        // When
        val events = states.flatMap { state ->
            syncEvents.mapNotNull { event ->
                mapper.mapEventOrNull(
                    event = event,
                    state = state,
                )
            }
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a deletion asked and one that runs WHEN mapping it THEN only the second is deleting`() {
        // Given
        val uiStates = listOf(DeleteVersionUiState.Idle, DeleteVersionUiState.Loading)

        // When
        val states = uiStates.map(mapper::mapDeleteState)

        // Then
        assertEquals(listOf(DeleteVersionState(isDeleting = false), DeleteVersionState(isDeleting = true)), states)
    }

    @Test
    fun `GIVEN a confirm and a cancel WHEN mapping the answer about the version THEN deletes it and cancels`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val uiEvents = events.map(mapper::mapDeleteEvent)

        // Then
        assertEquals(listOf(DeleteVersionUiEvent.OnConfirmDelete, DeleteVersionUiEvent.OnCancel), uiEvents)
    }

    @Test
    fun `GIVEN versions with an update WHEN mapping them THEN keeps their order and which are selected`() {
        // Given
        val items = listOf(
            PendingBibleUpdateItem(
                id = "NVI",
                name = "A version",
                size = 4_300_000,
                isSelected = true,
            ),
            PendingBibleUpdateItem(
                id = "NAA",
                name = "Another version",
                size = null,
                isSelected = false,
            ),
        )

        // When
        val state = mapper.mapPendingUpdates(items)

        // Then
        assertEquals(
            PendingUpdatesState(
                versions = listOf(
                    PendingUpdateState(
                        id = "NVI",
                        name = "A version",
                        sizeInBytes = 4_300_000,
                        isSelected = true,
                    ),
                    PendingUpdateState(
                        id = "NAA",
                        name = "Another version",
                        sizeInBytes = null,
                        isSelected = false,
                    ),
                ),
            ),
            state,
        )
    }

    @Test
    fun `GIVEN every event of the updates WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val events = listOf(
            PendingUpdatesEvent.Toggle("NVI"),
            PendingUpdatesEvent.Update,
            PendingUpdatesEvent.Dismiss,
        )

        // When
        val uiEvents = events.map(mapper::mapPendingUpdatesEvent)

        // Then
        assertEquals(
            listOf(
                PendingBibleUpdatesUiEvent.OnToggleVersion("NVI"),
                PendingBibleUpdatesUiEvent.OnUpdateClick,
                PendingBibleUpdatesUiEvent.OnDismissClick,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN versions the connection failed WHEN mapping it THEN names the cause`() {
        // Given
        val state = BibleVersionsUiState.Error(cause = ConnectionFailureCause.OFFLINE)

        // When
        val failureCause = mapper.mapState(state).failureCause

        // Then
        assertEquals(ConnectionCause.Offline, failureCause)
    }

    private fun success(
        groups: List<BibleVersionGroupUiModel> = emptyList(),
        searchQuery: String = "",
        searchCorrection: SearchCorrectionModel<String>? = null,
        filterOptions: List<FilterOptionModel<BibleVersionFilterType>> = emptyList(),
        isSyncEnabled: Boolean = true,
        isLoggedIn: Boolean = true,
    ): BibleVersionsUiState.Success = BibleVersionsUiState.Success(
        groups = groups,
        searchQuery = searchQuery,
        searchCorrection = searchCorrection,
        filterOptions = filterOptions,
        isFilterMenuVisible = false,
        isSyncEnabled = isSyncEnabled,
        isLoggedIn = isLoggedIn,
    )
}
