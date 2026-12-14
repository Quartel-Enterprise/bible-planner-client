package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.Job
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class InProcessEpisodeDownloadKeeperTest {
    private val key = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 1,
        language = Language.PORTUGUESE_BRAZIL,
    )

    @Test
    fun `GIVEN a download WHEN keeping and forgetting it THEN leaves it running and never expires it`() {
        // Given
        val keeper = InProcessEpisodeDownloadKeeper()
        val download = Job()
        var isExpired = false

        // When
        keeper.keep(
            key = key,
            download = download,
            onExpired = { isExpired = true },
        )
        keeper.forget(key)

        // Then
        assertTrue(download.isActive)
        assertFalse(isExpired)
    }
}
