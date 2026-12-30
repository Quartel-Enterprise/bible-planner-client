package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import com.quare.bibleplanner.feature.releasenotes.presentation.mapper.toVisibleNotes
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiAction
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiEvent
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState
import com.quare.bibleplanner.feature.releasenotes.presentation.model.VisibleReleaseNote
import com.quare.bibleplanner.windows.bridge.screen.account.toState
import com.quare.bibleplanner.windows.bridge.screen.help.LinkAction

internal class ReleaseNotesMapper {
    fun mapState(state: ReleaseNotesUiState): ReleaseNotesState = when (state) {
        ReleaseNotesUiState.Loading -> createEmpty(ReleaseNotesContent.Loading)

        ReleaseNotesUiState.Error -> createEmpty(ReleaseNotesContent.Failed)

        is ReleaseNotesUiState.Success -> if (state.hasNoReleases()) {
            createEmpty(ReleaseNotesContent.FirstVersion)
        } else {
            mapLoaded(state)
        }
    }

    fun mapEvent(event: ReleaseNotesEvent): ReleaseNotesUiEvent = when (event) {
        is ReleaseNotesEvent.SelectTab -> ReleaseNotesUiEvent.OnTabSelected(event.tab)
        is ReleaseNotesEvent.OpenRelease -> ReleaseNotesUiEvent.OnGithubVersionClicked(event.version)
        ReleaseNotesEvent.OpenAll -> ReleaseNotesUiEvent.OnGithubAllReleasesClicked
        ReleaseNotesEvent.Back -> ReleaseNotesUiEvent.OnBackClicked
    }

    fun mapAction(action: ReleaseNotesUiAction): LinkAction = when (action) {
        is ReleaseNotesUiAction.OpenUrl -> LinkAction.OpenLink(action.url)
    }

    private fun ReleaseNotesUiState.Success.hasNoReleases(): Boolean =
        latestRelease == null && upcomingReleases.isEmpty() && pastReleases.isEmpty()

    private fun mapLoaded(state: ReleaseNotesUiState.Success): ReleaseNotesState = ReleaseNotesState(
        content = ReleaseNotesContent.Loaded,
        tabs = state.availableTabs,
        tab = state.currentTab,
        releases = state.toVisibleNotes().map(::mapRelease),
    )

    private fun createEmpty(content: ReleaseNotesContent): ReleaseNotesState = ReleaseNotesState(
        content = content,
        tabs = emptyList(),
        tab = null,
        releases = emptyList(),
    )

    private fun mapRelease(release: VisibleReleaseNote): ReleaseState = ReleaseState(
        version = release.note.version,
        type = release.type,
        date = release.note.dateRepresentation?.toState(),
        hasPage = release.type.isClickable,
        changes = release.note.changes,
    )
}
