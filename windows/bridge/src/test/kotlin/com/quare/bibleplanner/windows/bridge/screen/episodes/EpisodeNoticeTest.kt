package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeNoticeTest {
    @Test
    fun `GIVEN every notice WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val notices = listOf(
            EpisodeNotice.PlaybackFailed,
            EpisodeNotice.DownloadFailed(isStorageFull = true),
        )

        // When
        val lines = notices.map { notice -> Json.encodeToString(EpisodeNotice.serializer(), notice) }

        // Then
        assertEquals(readContractLines("episode-notices.jsonl"), lines)
    }
}
