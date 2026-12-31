package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookdetails.fixture.FakeCoverSources
import com.quare.bibleplanner.feature.bookdetails.fixture.coverState
import com.quare.bibleplanner.feature.bookdetails.fixture.finishedRuth
import com.quare.bibleplanner.feature.bookdetails.fixture.halfReadRuth
import com.quare.bibleplanner.feature.bookdetails.fixture.passage
import com.quare.bibleplanner.feature.bookdetails.fixture.ruthFinalePassage
import com.quare.bibleplanner.feature.bookdetails.fixture.ruthScenePassage
import com.quare.bibleplanner.feature.bookdetails.fixture.seenRuth
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsCoverModel
import com.quare.bibleplanner.feature.bookdetails.presentation.model.CoverPassageModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookDetailsCoversTest {
    private lateinit var sources: FakeCoverSources
    private lateinit var covers: BookDetailsCovers

    private val noCover = BookDetailsCoverModel(
        cover = null,
        areAnimationsEnabled = false,
        passages = emptyList(),
    )

    @Test
    fun `GIVEN a flag not answered yet WHEN observing THEN says at once that there is no cover`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = null)

        // When
        val models = observe(BookId.RUT)

        // Then
        assertEquals(listOf(noCover), models)
    }

    @Test
    fun `GIVEN the flag off WHEN observing THEN has no cover nor animations nor passages`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        val models = observe(BookId.RUT)

        // Then
        assertEquals(listOf(noCover), models)
    }

    @Test
    fun `GIVEN a flag not answered yet WHEN it answers on THEN gives the cover with animations and passages`() =
        runTest {
            // Given
            prepareScenario(areCoversEnabled = null)
            val models = observe(BookId.RUT)

            // When
            sources.coversEnabled.value = true
            runCurrent()

            // Then
            assertEquals(
                BookDetailsCoverModel(
                    cover = BookCoverPresentationModel(
                        readShare = 0.5f,
                        isCheckVisible = false,
                        isFinaleVisible = false,
                    ),
                    areAnimationsEnabled = true,
                    passages = listOf(
                        CoverPassageModel(
                            reference = "3:15–17",
                            passage = ruthScenePassage,
                        ),
                    ),
                ),
                models.last(),
            )
        }

    @Test
    fun `GIVEN the animations setting and the passages loading WHEN observing THEN shows the cover still`() = runTest {
        // Given
        covers = BookDetailsCovers(
            observeCoversEnabled = { flowOf(true) },
            observeBookCoverState = { flowOf(halfReadRuth) },
            observeCoverAnimationsEnabled = { MutableSharedFlow() },
            observeCoverPassages = { MutableSharedFlow() },
        )

        // When
        val models = observe(BookId.RUT)

        // Then
        assertEquals(
            BookDetailsCoverModel(
                cover = BookCoverPresentationModel(
                    readShare = 0.5f,
                    isCheckVisible = false,
                    isFinaleVisible = false,
                ),
                areAnimationsEnabled = false,
                passages = emptyList(),
            ),
            models.last(),
        )
    }

    @Test
    fun `GIVEN the flag on WHEN it turns off THEN goes back to no cover`() = runTest {
        // Given
        prepareScenario()
        val models = observe(BookId.RUT)

        // When
        sources.coversEnabled.value = false
        runCurrent()

        // Then
        assertEquals(noCover, models.last())
    }

    @Test
    fun `GIVEN the flag turned off WHEN the book is finished THEN tells nothing`() = runTest {
        // Given
        prepareScenario()
        val models = observe(BookId.RUT)
        sources.coversEnabled.value = false
        runCurrent()
        val countWhenTurnedOff = models.size

        // When
        sources.states.value = listOf(seenRuth)
        sources.passages.value = listOf(ruthScenePassage, ruthFinalePassage)
        runCurrent()

        // Then
        assertEquals(countWhenTurnedOff, models.size)
        assertEquals(noCover, models.last())
    }

    @Test
    fun `GIVEN a finished book with its finale not seen WHEN observing THEN shows the check without the finale`() =
        runTest {
            // Given
            prepareScenario(states = listOf(finishedRuth))

            // When
            val models = observe(BookId.RUT)

            // Then
            assertEquals(
                BookCoverPresentationModel(
                    readShare = 1f,
                    isCheckVisible = true,
                    isFinaleVisible = false,
                ),
                models.last().cover,
            )
        }

    @Test
    fun `GIVEN a finished book WHEN its finale is seen THEN shows the check and the finale`() = runTest {
        // Given
        prepareScenario(states = listOf(finishedRuth))
        val models = observe(BookId.RUT)

        // When
        sources.states.value = listOf(seenRuth)
        runCurrent()

        // Then
        assertEquals(
            BookCoverPresentationModel(
                readShare = 1f,
                isCheckVisible = true,
                isFinaleVisible = true,
            ),
            models.last().cover,
        )
    }

    @Test
    fun `GIVEN only another book stored WHEN observing THEN has no cover`() = runTest {
        // Given
        val finishedAmos = coverState(
            bookId = BookId.AMO,
            readShare = 1f,
            finale = BookFinaleState.SEEN,
        )
        prepareScenario(states = listOf(finishedAmos))

        // When
        val models = observe(BookId.RUT)

        // Then
        assertNull(models.last().cover)
    }

    @Test
    fun `GIVEN the animations switched off WHEN observing THEN keeps the cover without animations`() = runTest {
        // Given
        prepareScenario(areAnimationsEnabled = false)

        // When
        val models = observe(BookId.RUT)

        // Then
        assertFalse(models.last().areAnimationsEnabled)
        assertEquals(0.5f, models.last().cover?.readShare)
    }

    @Test
    fun `GIVEN the animations switched off WHEN the person switches them on THEN follows the switch`() = runTest {
        // Given
        prepareScenario(areAnimationsEnabled = false)
        val models = observe(BookId.RUT)

        // When
        sources.animationsEnabled.value = true
        runCurrent()

        // Then
        assertTrue(models.last().areAnimationsEnabled)
    }

    @Test
    fun `GIVEN three passages of one verse WHEN observing THEN writes each as chapter and verse in order`() = runTest {
        // Given
        val passages = listOf(1 to 1, 5 to 8, 5 to 24).map { (chapterNumber, verse) ->
            passage(
                bookId = BookId.AMO,
                chapterNumber = chapterNumber,
                startVerse = verse,
                endVerse = null,
                isChapterRead = false,
            )
        }
        prepareScenario(passages = passages)

        // When
        val models = observe(BookId.AMO)

        // Then
        assertEquals(listOf("1:1", "5:8", "5:24"), models.last().references())
        assertEquals(passages, models.last().passages.map(CoverPassageModel::passage))
    }

    @Test
    fun `GIVEN a book of a single chapter WHEN observing THEN its reference still names the chapter`() = runTest {
        // Given
        val obadiahPassage = passage(
            bookId = BookId.OBA,
            chapterNumber = 1,
            startVerse = 3,
            endVerse = 4,
            isChapterRead = false,
        )
        prepareScenario(passages = listOf(obadiahPassage))

        // When
        val models = observe(BookId.OBA)

        // Then
        assertEquals(listOf("1:3–4"), models.last().references())
    }

    @Test
    fun `GIVEN the scene passage alone WHEN the finale passage arrives THEN adds it after the scene`() = runTest {
        // Given
        prepareScenario(states = listOf(finishedRuth))
        val models = observe(BookId.RUT)
        val referencesBefore = models.last().references()

        // When
        sources.passages.value = listOf(ruthScenePassage, ruthFinalePassage)
        runCurrent()

        // Then
        assertEquals(listOf("3:15–17"), referencesBefore)
        assertEquals(listOf("3:15–17", "4:17–22"), models.last().references())
    }

    @Test
    fun `GIVEN the finale passage told WHEN it is no longer emitted THEN leaves it out`() = runTest {
        // Given
        prepareScenario(
            states = listOf(seenRuth),
            passages = listOf(ruthScenePassage, ruthFinalePassage),
        )
        val models = observe(BookId.RUT)

        // When
        sources.passages.value = listOf(ruthScenePassage)
        runCurrent()

        // Then
        assertEquals(listOf("3:15–17"), models.last().references())
    }

    private fun BookDetailsCoverModel.references(): List<String> = passages.map(CoverPassageModel::reference)

    // Every value the page gets, the later ones too, as it keeps observing until the test ends.
    private fun TestScope.observe(bookId: BookId): List<BookDetailsCoverModel> {
        val models = mutableListOf<BookDetailsCoverModel>()
        backgroundScope.launch { covers.observe(bookId).collect(models::add) }
        runCurrent()
        return models
    }

    private fun prepareScenario(
        areCoversEnabled: Boolean? = true,
        areAnimationsEnabled: Boolean = true,
        states: List<BookCoverState> = listOf(halfReadRuth),
        passages: List<ScripturePassage> = listOf(ruthScenePassage),
    ) {
        sources = FakeCoverSources(
            areCoversEnabled = areCoversEnabled,
            areAnimationsEnabled = areAnimationsEnabled,
            states = states,
            passages = passages,
        )
        covers = sources.createCovers()
    }
}
