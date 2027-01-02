package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import com.quare.bibleplanner.windows.bridge.screen.search.SearchCorrectionState
import com.quare.bibleplanner.windows.bridge.screen.search.SearchSuggestionState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VersionsStateTest {
    @Test
    fun `GIVEN loaded versions WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = VersionsState(
            status = VersionsStatus.Loaded,
            groups = listOf(
                VersionGroupState(
                    language = "pt-BR",
                    versions = listOf(
                        VersionState(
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
                        ),
                        VersionState(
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
                        ),
                    ),
                ),
            ),
            searchQuery = "nvj",
            searchCorrection = SearchCorrectionState(
                shownName = "NVI",
                typedQuery = "nvj",
                suggestions = listOf(
                    SearchSuggestionState(
                        id = "NAA",
                        name = "NAA",
                    ),
                ),
            ),
            filters = listOf(
                VersionFilterState(
                    language = null,
                    isSelected = true,
                ),
                VersionFilterState(
                    language = "pt-BR",
                    isSelected = false,
                ),
            ),
            isSyncOn = true,
            failureCause = ConnectionCause.WrongClock,
        )

        // When
        val json = Json.encodeToString(VersionsState.serializer(), state)

        // Then
        assertEquals(readContractLines("bible-versions-state.json").single(), json)
    }
}
