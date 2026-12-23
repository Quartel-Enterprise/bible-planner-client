package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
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
    private lateinit var recordedUnlocks: MutableList<Pair<ChapterLocationModel, ListeningUnlockSource>>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        recordedUnlocks = mutableListOf()
        trackedEvents = mutableListOf()
        useCase = UnlockFreeChapterListeningUseCase(
            recordChapterListeningUnlock = { chapter, source -> recordedUnlocks += chapter to source },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    @Test
    fun `GIVEN the free chapter of the day WHEN unlocking a chapter with it THEN records it as the free one`() =
        runTest {
            // When
            useCase(genesisThree)

            // Then
            assertEquals(listOf(genesisThree to ListeningUnlockSource.FREE), recordedUnlocks)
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
