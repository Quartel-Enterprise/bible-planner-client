package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class SilentEpisodeDownloadNotifierTest {
    private val notifier = SilentEpisodeDownloadNotifier()

    @Test
    fun `GIVEN a platform that shows nothing WHEN a download is shown THEN every call returns at once`() = runTest {
        // Given
        val key = EpisodeDownloadKeyModel(
            bookId = BookId.GEN,
            episode = 3,
            language = Language.ENGLISH,
        )

        // When
        val result = runCatching {
            notifier.keepOnly(setOf(key))
            notifier.showStarted(key)
            notifier.showProgress(
                key = key,
                progress = 0.5f,
            )
            notifier.showPaused(key)
            notifier.showFailed(key)
            notifier.showComplete(key)
            notifier.dismiss(key)
        }

        // Then
        assertTrue(result.isSuccess)
        assertEquals(0L, testScheduler.currentTime)
    }
}
