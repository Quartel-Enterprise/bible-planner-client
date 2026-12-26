package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseVersionType
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeKind
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReleaseNotesStateTest {
    @Test
    fun `GIVEN the latest version WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ReleaseNotesState(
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
                    changes = listOf("A change", "Another change"),
                ),
            ),
        )

        // When
        val json = Json.encodeToString(ReleaseNotesState.serializer(), state)

        // Then
        assertEquals(readContractLines("release-notes-state.json").single(), json)
    }
}
