package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DownloadsActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            DownloadsAction.VersionEnded(
                id = "version-nvi",
                name = "NVI",
                isSuccess = true,
            ),
            DownloadsAction.EpisodeEnded(
                id = "episode-GEN-3-ENGLISH",
                bookId = BookId.GEN,
                episode = 3,
                isSuccess = false,
            ),
            DownloadsAction.Dismiss(id = "version-nvi"),
            DownloadsAction.DismissEpisodes,
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(DownloadsAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("downloads-actions.jsonl"), lines)
    }
}
