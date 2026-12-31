package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.covers.testing.FakeBookFinaleRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.books.fixture.coverBook
import com.quare.bibleplanner.feature.books.fixture.getTestBookCoverState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BooksCoversTest {
    private lateinit var covers: BooksCovers
    private lateinit var finaleRepository: FakeBookFinaleRepository
    private lateinit var animationsEnabled: MutableSharedFlow<Boolean>

    // What the finished book's cover and the animations answered as each change was told.
    private lateinit var changes: List<Pair<BookCoverPresentationModel?, Boolean>>

    private val finishedBook = coverBook(
        id = BookId.RUT,
        chaptersReadAt = listOf(10L, 20L),
    )
    private val unseenCover = BookCoverPresentationModel(
        readShare = 1f,
        isCheckVisible = true,
        isFinaleVisible = false,
    )
    private val seenCover = unseenCover.copy(isFinaleVisible = true)

    @Test
    fun `GIVEN a book partly read WHEN asking for its cover THEN gives the share without a check`() = runTest {
        // Given
        prepareScenario()
        val book = coverBook(
            id = BookId.RUT,
            chaptersReadAt = listOf(10L, null, null, null),
        )

        // When
        val cover = covers.getCoverOrNull(book)

        // Then
        assertEquals(
            BookCoverPresentationModel(
                readShare = 0.25f,
                isCheckVisible = false,
                isFinaleVisible = false,
            ),
            cover,
        )
    }

    @Test
    fun `GIVEN a book without chapters WHEN asking for its cover THEN nothing is read`() = runTest {
        // Given
        prepareScenario()
        val book = coverBook(
            id = BookId.RUT,
            chaptersReadAt = emptyList(),
        )

        // When
        val cover = covers.getCoverOrNull(book)

        // Then
        assertEquals(
            BookCoverPresentationModel(
                readShare = 0f,
                isCheckVisible = false,
                isFinaleVisible = false,
            ),
            cover,
        )
    }

    @Test
    fun `GIVEN only the finale of another book seen WHEN asking for a finished cover THEN hides its finale`() =
        runTest {
            // Given
            prepareScenario(seenCompletions = mapOf(BookId.AMO to 20L))

            // When
            val cover = covers.getCoverOrNull(finishedBook)

            // Then
            assertEquals(unseenCover, cover)
        }

    @Test
    fun `GIVEN the finale of this completion seen WHEN asking for the cover THEN shows the finale`() = runTest {
        // Given
        prepareScenario(seenCompletions = mapOf(BookId.RUT to 20L))

        // When
        val cover = covers.getCoverOrNull(finishedBook)

        // Then
        assertEquals(seenCover, cover)
    }

    @Test
    fun `GIVEN a finale seen WHEN the book is finished again later THEN hides the finale once more`() = runTest {
        // Given
        prepareScenario(seenCompletions = mapOf(BookId.RUT to 20L))
        val finishedAgain = coverBook(
            id = BookId.RUT,
            chaptersReadAt = listOf(10L, 30L),
        )

        // When
        val cover = covers.getCoverOrNull(finishedAgain)

        // Then
        assertEquals(unseenCover, cover)
    }

    @Test
    fun `GIVEN a finale seen WHEN a chapter is unmarked THEN shows neither the check nor the finale`() = runTest {
        // Given
        prepareScenario(seenCompletions = mapOf(BookId.RUT to 20L))
        val unmarked = coverBook(
            id = BookId.RUT,
            chaptersReadAt = listOf(null, 20L),
        )

        // When
        val cover = covers.getCoverOrNull(unmarked)

        // Then
        assertEquals(
            BookCoverPresentationModel(
                readShare = 0.5f,
                isCheckVisible = false,
                isFinaleVisible = false,
            ),
            cover,
        )
    }

    @Test
    fun `GIVEN a finale not seen WHEN another device sees it THEN tells the change with the finale`() = runTest {
        // Given
        prepareScenario()

        // When
        finaleRepository.seenCompletions.value = mapOf(BookId.RUT to 20L)
        runCurrent()

        // Then
        assertEquals(seenCover to true, changes.last())
    }

    @Test
    fun `GIVEN the animations off WHEN the person turns them on THEN tells the change`() = runTest {
        // Given
        prepareScenario(areAnimationsEnabled = false)
        val wereEnabled = covers.areAnimationsEnabled

        // When
        animationsEnabled.emit(true)
        runCurrent()

        // Then
        assertFalse(wereEnabled)
        assertTrue(covers.areAnimationsEnabled)
        assertEquals(listOf(unseenCover to false, unseenCover to true), changes)
    }

    @Test
    fun `GIVEN a setting of the animations that never answers WHEN asking for a cover THEN has still covers`() =
        runTest {
            // Given
            prepareScenario(areAnimationsEnabled = null)

            // When
            val cover = covers.getCoverOrNull(finishedBook)

            // Then
            assertEquals(unseenCover, cover)
            assertFalse(covers.areAnimationsEnabled)
        }

    private fun TestScope.prepareScenario(
        areAnimationsEnabled: Boolean? = true,
        seenCompletions: Map<BookId, Long> = emptyMap(),
    ) {
        animationsEnabled = MutableSharedFlow(replay = 1)
        areAnimationsEnabled?.let(animationsEnabled::tryEmit)
        finaleRepository = FakeBookFinaleRepository()
        finaleRepository.seenCompletions.value = seenCompletions
        covers = BooksCovers(
            observeCoverAnimationsEnabled = { animationsEnabled },
            finaleRepository = finaleRepository,
            getBookCoverState = ::getTestBookCoverState,
        )
        changes = mutableListOf<Pair<BookCoverPresentationModel?, Boolean>>().also { collected ->
            backgroundScope.launch {
                covers.observeChanges().collect {
                    collected += covers.getCoverOrNull(finishedBook) to covers.areAnimationsEnabled
                }
            }
        }
        runCurrent()
    }
}
