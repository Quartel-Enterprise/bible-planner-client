package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class UnlockFreeChapterListeningUseCaseTest {
    private val genesisThree = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private lateinit var useCase: UnlockFreeChapterListeningUseCase
    private lateinit var recordedChapters: MutableList<ChapterLocationModel>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        recordedChapters = mutableListOf()
        trackedEvents = mutableListOf()
        useCase = UnlockFreeChapterListeningUseCase(
            recordChapterListeningUnlock = { chapter -> recordedChapters += chapter },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    @Test
    fun `GIVEN the free chapter of the day WHEN unlocking a chapter with it THEN records that chapter as unlocked`() =
        runTest {
            // When
            useCase(genesisThree)

            // Then
            assertEquals(listOf(genesisThree), recordedChapters)
        }

    @Test
    fun `GIVEN the free chapter of the day WHEN unlocking a chapter with it THEN tracks the free unlock once`() =
        runTest {
            // When
            useCase(genesisThree)

            // Then
            assertEquals(
                listOf(
                    "chapter_listening_free_unlocked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "chapter_number" to 3,
                    ),
                ),
                trackedEvents,
            )
        }
}
