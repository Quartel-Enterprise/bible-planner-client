package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DownloadUpcomingChaptersUseCaseTest {
    private val chapters = (1..4).map { number ->
        ChapterRef(
            bibleVersionId = "ACF",
            bookId = BookId.GEN,
            chapterNumber = number,
        )
    }

    private lateinit var requestedChapters: MutableList<ChapterRef>
    private lateinit var downloadUpcomingChapters: DownloadUpcomingChaptersUseCase

    @Test
    fun `GIVEN chapters to come WHEN downloading THEN asks for each one in order`() = runTest {
        // Given
        prepareScenario()

        // When
        downloadUpcomingChapters(chapters)

        // Then
        assertEquals(chapters, requestedChapters)
    }

    @Test
    fun `GIVEN a chapter that fails WHEN downloading THEN leaves the others for the next time`() = runTest {
        // Given
        prepareScenario(failingChapterNumber = 2)

        // When
        downloadUpcomingChapters(chapters)

        // Then
        assertEquals(chapters.take(2), requestedChapters)
    }

    private fun prepareScenario(failingChapterNumber: Int? = null) {
        requestedChapters = mutableListOf()
        downloadUpcomingChapters = DownloadUpcomingChaptersUseCase { chapter ->
            requestedChapters += chapter
            if (chapter.chapterNumber == failingChapterNumber) {
                Result.failure(IllegalStateException("server error"))
            } else {
                Result.success(Unit)
            }
        }
    }
}
