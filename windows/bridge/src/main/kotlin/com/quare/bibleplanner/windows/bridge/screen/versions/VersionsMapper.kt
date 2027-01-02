package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
import com.quare.bibleplanner.feature.bibleversion.presentation.model.PendingBibleUpdateItem
import com.quare.bibleplanner.feature.bibleversion.presentation.model.PendingBibleUpdatesUiEvent
import com.quare.bibleplanner.feature.deleteversion.presentation.model.DeleteVersionUiEvent
import com.quare.bibleplanner.feature.deleteversion.presentation.model.DeleteVersionUiState
import com.quare.bibleplanner.windows.bridge.screen.connection.toState
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import com.quare.bibleplanner.windows.bridge.screen.search.toState

internal class VersionsMapper {
    fun mapState(state: BibleVersionsUiState): VersionsState {
        val success = state as? BibleVersionsUiState.Success
        return VersionsState(
            failureCause = (state as? BibleVersionsUiState.Error)?.cause?.toState(),
            status = when (state) {
                BibleVersionsUiState.Loading -> VersionsStatus.Loading
                is BibleVersionsUiState.Success -> VersionsStatus.Loaded
                is BibleVersionsUiState.Error -> VersionsStatus.Failed
            },
            groups = success?.groups.orEmpty().map { group ->
                VersionGroupState(
                    language = group.language.toLocaleTag(),
                    versions = group.versions.map(::mapVersion),
                )
            },
            searchQuery = success?.searchQuery.orEmpty(),
            searchCorrection = success?.searchCorrection?.toState { id -> id },
            filters = success?.filterOptions.orEmpty().map { option ->
                VersionFilterState(
                    language = (option.type as? BibleVersionFilterType.ByLanguage)?.language?.toLocaleTag(),
                    isSelected = option.isSelected,
                )
            },
            isSyncOn = success != null && success.isLoggedIn && success.isSyncEnabled,
        )
    }

    // Why: null for a suggestion the state no longer has, and for a language this app doesn't know.
    fun mapEventOrNull(
        event: VersionsEvent,
        state: BibleVersionsUiState,
    ): BibleVersionUiEvent? = when (event) {
        is VersionsEvent.Select -> BibleVersionUiEvent.OnSelect(event.id)

        is VersionsEvent.Download -> BibleVersionUiEvent.OnDownload(event.id)

        is VersionsEvent.Pause -> BibleVersionUiEvent.OnPause(event.id)

        is VersionsEvent.Resume -> BibleVersionUiEvent.OnResume(event.id)

        is VersionsEvent.Update -> BibleVersionUiEvent.OnUpdate(event.id)

        is VersionsEvent.Delete -> BibleVersionUiEvent.OnDelete(event.id)

        is VersionsEvent.Search -> BibleVersionUiEvent.OnSearchQueryChange(event.query)

        is VersionsEvent.SelectSuggestion ->
            (state as? BibleVersionsUiState.Success)
                ?.searchCorrection
                ?.suggestions
                ?.find { suggestion -> suggestion.id == event.id }
                ?.let(BibleVersionUiEvent::OnSearchSuggestionClick)

        VersionsEvent.OpenFilters -> BibleVersionUiEvent.OnToggleFilterMenu

        VersionsEvent.DismissFilters -> BibleVersionUiEvent.OnDismissFilterMenu

        is VersionsEvent.ToggleFilter -> mapFilterOrNull(event.language)?.let(BibleVersionUiEvent::OnToggleFilter)

        VersionsEvent.ClearFilters -> BibleVersionUiEvent.OnClearFiltersClick

        is VersionsEvent.SetSync -> (state as? BibleVersionsUiState.Success)?.let { success ->
            if (success.isLoggedIn) {
                BibleVersionUiEvent.SyncToggleClicked(event.isOn)
            } else {
                BibleVersionUiEvent.SyncToggleBlockedClicked
            }
        }

        VersionsEvent.Retry -> BibleVersionUiEvent.TryToDownloadBibleVersionsAgain

        VersionsEvent.Back -> BibleVersionUiEvent.OnDismiss
    }

    fun mapDeleteState(state: DeleteVersionUiState): DeleteVersionState = DeleteVersionState(
        isDeleting = state == DeleteVersionUiState.Loading,
    )

    fun mapDeleteEvent(event: ConfirmationEvent): DeleteVersionUiEvent = when (event) {
        ConfirmationEvent.Confirm -> DeleteVersionUiEvent.OnConfirmDelete
        ConfirmationEvent.Cancel -> DeleteVersionUiEvent.OnCancel
    }

    fun mapPendingUpdates(items: List<PendingBibleUpdateItem>): PendingUpdatesState = PendingUpdatesState(
        versions = items.map { item ->
            PendingUpdateState(
                id = item.id,
                name = item.name,
                sizeInBytes = item.size,
                isSelected = item.isSelected,
            )
        },
    )

    fun mapPendingUpdatesEvent(event: PendingUpdatesEvent): PendingBibleUpdatesUiEvent = when (event) {
        is PendingUpdatesEvent.Toggle -> PendingBibleUpdatesUiEvent.OnToggleVersion(event.id)
        PendingUpdatesEvent.Update -> PendingBibleUpdatesUiEvent.OnUpdateClick
        PendingUpdatesEvent.Dismiss -> PendingBibleUpdatesUiEvent.OnDismissClick
    }

    private fun mapFilterOrNull(language: String?): BibleVersionFilterType? = if (language == null) {
        BibleVersionFilterType.Downloaded
    } else {
        language.toLanguageOrNull()?.let(BibleVersionFilterType::ByLanguage)
    }

    private fun mapVersion(model: BibleModel): VersionState = VersionState(
        id = model.version.id,
        name = model.version.name,
        isSelected = model.isSelected,
        isWaitingForDownload = model.isWaitingForDownload,
        hasPendingUpdate = model.hasPendingUpdate,
        download = model.downloadStatus.toState(),
        sizeInBytes = model.version.size,
    )
}
