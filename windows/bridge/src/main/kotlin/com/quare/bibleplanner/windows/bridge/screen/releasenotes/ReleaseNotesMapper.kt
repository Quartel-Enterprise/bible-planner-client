package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import com.quare.bibleplanner.feature.releasenotes.presentation.mapper.toVisibleNotes
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiAction
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiEvent
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState
import com.quare.bibleplanner.feature.releasenotes.presentation.model.VisibleReleaseNote
import com.quare.bibleplanner.windows.bridge.screen.account.toState
import com.quare.bibleplanner.windows.bridge.screen.help.LinkAction

internal class ReleaseNotesMapper {
    fun mapState(
        state: ReleaseNotesUiState,
        isFirstVersion: Boolean,
    ): ReleaseNotesState = when (state) {
        ReleaseNotesUiState.Loading -> createEmpty(ReleaseNotesContent.Loading)

        ReleaseNotesUiState.Error -> createEmpty(ReleaseNotesContent.Failed)

        is ReleaseNotesUiState.Success -> if (state.hasNoReleases()) {
            createEmpty(if (isFirstVersion) ReleaseNotesContent.FirstVersion else ReleaseNotesContent.Empty)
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

    private fun mapLoaded(state: ReleaseNotesUiState.Success): ReleaseNotesState {
        // Why: with a single version to tell, that tab would open on nothing.
        val tabs = state.availableTabs.filter { tab ->
            tab != ReleaseNotesTab.PAST_VERSIONS || state.pastReleases.isNotEmpty()
        }
        // Why: the notes arrive again, and the past versions picked before may no longer be there to show.
        val shown = state.takeIf { state.currentTab in tabs } ?: state.copy(currentTab = ReleaseNotesTab.LATEST)
        return ReleaseNotesState(
            content = ReleaseNotesContent.Loaded,
            tabs = tabs,
            tab = shown.currentTab,
            releases = shown.toVisibleNotes().map(::mapRelease),
        )
    }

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
