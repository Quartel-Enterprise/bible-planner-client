package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import com.quare.bibleplanner.core.date.DateRepresentation
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiAction
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiEvent
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseVersionType
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeKind
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeState
import com.quare.bibleplanner.windows.bridge.screen.help.LinkAction
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReleaseNotesMapperTest {
    private val mapper = ReleaseNotesMapper()

    @Test
    fun `GIVEN notes that load or failed WHEN mapping the state THEN has only that content`() {
        // Given
        val states = listOf(ReleaseNotesUiState.Loading, ReleaseNotesUiState.Error)

        // When
        val mapped = states.map(::mapState)

        // Then
        assertEquals(
            listOf(ReleaseNotesContent.Loading, ReleaseNotesContent.Failed).map { content ->
                ReleaseNotesState(
                    content = content,
                    tabs = emptyList(),
                    tab = null,
                    releases = emptyList(),
                )
            },
            mapped,
        )
    }

    @Test
    fun `GIVEN no version to tell on the first version WHEN mapping the state THEN says it is the first one`() {
        // Given
        val state = noReleasesState()

        // When
        val mapped = mapState(state)

        // Then
        assertEquals(
            ReleaseNotesState(
                content = ReleaseNotesContent.FirstVersion,
                tabs = emptyList(),
                tab = null,
                releases = emptyList(),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN no version to tell on a later version WHEN mapping the state THEN says there is nothing to tell`() {
        // Given
        val state = noReleasesState()

        // When
        val mapped = mapState(
            state = state,
            isFirstVersion = false,
        )

        // Then
        assertEquals(ReleaseNotesContent.Empty, mapped.content)
    }

    @Test
    fun `GIVEN a single version to tell WHEN mapping the state THEN leaves the past versions tab out`() {
        // Given
        val state = successState(currentTab = ReleaseNotesTab.LATEST).copy(pastReleases = emptyList())

        // When
        val mapped = mapState(state)

        // Then
        assertEquals(listOf(ReleaseNotesTab.LATEST, ReleaseNotesTab.UPCOMING), mapped.tabs)
    }

    @Test
    fun `GIVEN the past versions tab and no past version WHEN mapping the state THEN shows the latest one`() {
        // Given
        val state = successState(currentTab = ReleaseNotesTab.PAST_VERSIONS).copy(pastReleases = emptyList())

        // When
        val mapped = mapState(state)

        // Then
        assertEquals(
            Pair(ReleaseNotesTab.LATEST, listOf("2.18.0")),
            Pair(mapped.tab, mapped.releases.map(ReleaseState::version)),
        )
    }

    @Test
    fun `GIVEN the latest tab WHEN mapping the state THEN has the tabs and only the latest version`() {
        // Given
        val state = successState(currentTab = ReleaseNotesTab.LATEST)

        // When
        val mapped = mapState(state)

        // Then
        assertEquals(
            ReleaseNotesState(
                content = ReleaseNotesContent.Loaded,
                tabs = listOf(ReleaseNotesTab.PAST_VERSIONS, ReleaseNotesTab.LATEST, ReleaseNotesTab.UPCOMING),
                tab = ReleaseNotesTab.LATEST,
                releases = listOf(
                    ReleaseState(
                        version = "2.18.0",
                        type = ReleaseVersionType.LATEST,
                        date = RelativeTimeState(
                            kind = RelativeTimeKind.DaysAgo,
                            count = 3,
                            date = null,
                        ),
                        hasPage = true,
                        changes = listOf("A change of 2.18.0", "Another change"),
                    ),
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the upcoming tab WHEN mapping the state THEN has only the upcoming versions without a page`() {
        // Given
        val state = successState(currentTab = ReleaseNotesTab.UPCOMING)

        // When
        val mapped = mapState(state)

        // Then
        assertEquals(ReleaseNotesTab.UPCOMING, mapped.tab)
        assertEquals(
            listOf(
                ReleaseState(
                    version = "2.19.0",
                    type = ReleaseVersionType.UPCOMING,
                    date = null,
                    hasPage = false,
                    changes = listOf("A change of 2.19.0", "Another change"),
                ),
            ),
            mapped.releases,
        )
    }

    @Test
    fun `GIVEN the tab of the past versions WHEN mapping the state THEN has each of them in order with a page`() {
        // Given
        val state = successState(currentTab = ReleaseNotesTab.PAST_VERSIONS)

        // When
        val mapped = mapState(state)

        // Then
        assertEquals(ReleaseNotesTab.PAST_VERSIONS, mapped.tab)
        assertEquals(
            listOf(
                ReleaseState(
                    version = "2.17.0",
                    type = ReleaseVersionType.PAST,
                    date = RelativeTimeState(
                        kind = RelativeTimeKind.LastMonth,
                        count = null,
                        date = null,
                    ),
                    hasPage = true,
                    changes = listOf("A change of 2.17.0", "Another change"),
                ),
                ReleaseState(
                    version = "2.16.0",
                    type = ReleaseVersionType.PAST,
                    date = null,
                    hasPage = true,
                    changes = listOf("A change of 2.16.0", "Another change"),
                ),
            ),
            mapped.releases,
        )
    }

    @Test
    fun `GIVEN only past versions WHEN mapping the state THEN has only their tab`() {
        // Given
        val state = successState(currentTab = ReleaseNotesTab.PAST_VERSIONS).copy(
            latestRelease = null,
            upcomingReleases = emptyList(),
            availableTabs = listOf(ReleaseNotesTab.PAST_VERSIONS),
        )

        // When
        val tabs = mapState(state).tabs

        // Then
        assertEquals(listOf(ReleaseNotesTab.PAST_VERSIONS), tabs)
    }

    @Test
    fun `GIVEN each event WHEN mapping it THEN is the one of the shared screen`() {
        // Given
        val events = listOf(
            ReleaseNotesEvent.SelectTab(ReleaseNotesTab.UPCOMING),
            ReleaseNotesEvent.OpenRelease("2.18.0"),
            ReleaseNotesEvent.OpenAll,
            ReleaseNotesEvent.Back,
        )

        // When
        val mapped = events.map(mapper::mapEvent)

        // Then
        assertEquals(
            listOf(
                ReleaseNotesUiEvent.OnTabSelected(ReleaseNotesTab.UPCOMING),
                ReleaseNotesUiEvent.OnGithubVersionClicked("2.18.0"),
                ReleaseNotesUiEvent.OnGithubAllReleasesClicked,
                ReleaseNotesUiEvent.OnBackClicked,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a page to open WHEN mapping the action THEN crosses with its address`() {
        // Given
        val action = ReleaseNotesUiAction.OpenUrl("https://example.com")

        // When
        val mapped = mapper.mapAction(action)

        // Then
        assertEquals(LinkAction.OpenLink("https://example.com"), mapped)
    }

    private fun note(
        version: String,
        dateRepresentation: DateRepresentation?,
    ): ReleaseNoteModel = ReleaseNoteModel(
        version = version,
        changes = listOf("A change of $version", "Another change"),
        dateRepresentation = dateRepresentation,
    )

    private fun mapState(
        state: ReleaseNotesUiState,
        isFirstVersion: Boolean = true,
    ): ReleaseNotesState = mapper.mapState(
        state = state,
        isFirstVersion = isFirstVersion,
    )

    private fun noReleasesState(): ReleaseNotesUiState.Success = ReleaseNotesUiState.Success(
        latestRelease = null,
        upcomingReleases = emptyList(),
        pastReleases = emptyList(),
        currentTab = ReleaseNotesTab.LATEST,
        availableTabs = listOf(ReleaseNotesTab.PAST_VERSIONS, ReleaseNotesTab.LATEST),
    )

    private fun successState(currentTab: ReleaseNotesTab): ReleaseNotesUiState.Success = ReleaseNotesUiState.Success(
        latestRelease = note(
            version = "2.18.0",
            dateRepresentation = DateRepresentation.DaysAgo(3),
        ),
        upcomingReleases = listOf(
            note(
                version = "2.19.0",
                dateRepresentation = null,
            ),
        ),
        pastReleases = listOf(
            note(
                version = "2.17.0",
                dateRepresentation = DateRepresentation.LastMonth,
            ),
            note(
                version = "2.16.0",
                dateRepresentation = null,
            ),
        ),
        currentTab = currentTab,
        availableTabs = listOf(ReleaseNotesTab.PAST_VERSIONS, ReleaseNotesTab.LATEST, ReleaseNotesTab.UPCOMING),
    )
}
