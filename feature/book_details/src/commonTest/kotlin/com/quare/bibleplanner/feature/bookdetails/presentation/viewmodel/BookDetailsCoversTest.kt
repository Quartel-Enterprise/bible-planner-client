package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.feature.bookdetails.fixture.COMPLETED_AT
import com.quare.bibleplanner.feature.bookdetails.fixture.FakeCoverSources
import com.quare.bibleplanner.feature.bookdetails.fixture.book
import com.quare.bibleplanner.feature.bookdetails.fixture.coverVerses
import com.quare.bibleplanner.feature.bookdetails.fixture.finishedCover
import com.quare.bibleplanner.feature.bookdetails.fixture.finishedRuth
import com.quare.bibleplanner.feature.bookdetails.fixture.halfReadRuth
import com.quare.bibleplanner.feature.bookdetails.fixture.ruthScenePassage
import com.quare.bibleplanner.feature.bookdetails.fixture.ruthVerses
import com.quare.bibleplanner.feature.bookdetails.fixture.seenCover
import com.quare.bibleplanner.feature.bookdetails.fixture.unfinishedCover
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsCoverModel
import com.quare.bibleplanner.feature.bookdetails.presentation.model.CoverPassageModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookDetailsCoversTest {
    private lateinit var sources: FakeCoverSources
    private lateinit var covers: BookDetailsCovers

    private val noCover = BookDetailsCoverModel(
        cover = null,
        finale = null,
        areAnimationsEnabled = false,
        passages = emptyList(),
    )

    private val halfReadRuthModel = BookDetailsCoverModel(
        cover = unfinishedCover,
        finale = BookFinaleState.NOT_FINISHED,
        areAnimationsEnabled = true,
        passages = listOf(
            CoverPassageModel(
                reference = "3:15–17",
                passage = ruthScenePassage,
            ),
        ),
    )

    @Test
    fun `GIVEN a flag not answered yet WHEN observing THEN says at once that there is no cover`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = null)

        // When
        val models = observe(halfReadRuth)

        // Then
        assertEquals(listOf(noCover), models)
    }

    @Test
    fun `GIVEN the flag off WHEN observing THEN has no cover nor animations nor passages`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = false)

        // When
        val models = observe(halfReadRuth)

        // Then
        assertEquals(listOf(noCover), models)
    }

    @Test
    fun `GIVEN a flag not answered yet WHEN it answers on THEN gives the cover with animations and passages`() =
        runTest {
            // Given
            prepareScenario(areCoversEnabled = null)
            val models = observe(halfReadRuth)

            // When
            sources.coversEnabled.value = true
            runCurrent()

            // Then
            assertEquals(halfReadRuthModel, models.last())
        }

    @Test
    fun `GIVEN the flag on WHEN it turns off THEN goes back to no cover`() = runTest {
        // Given
        prepareScenario()
        val models = observe(halfReadRuth)

        // When
        sources.coversEnabled.value = false
        runCurrent()

        // Then
        assertEquals(noCover, models.last())
    }

    @Test
    fun `GIVEN the flag turned off WHEN the finale is seen THEN tells nothing`() = runTest {
        // Given
        prepareScenario()
        val models = observe(finishedRuth)
        sources.coversEnabled.value = false
        runCurrent()
        val countWhenTurnedOff = models.size

        // When
        sources.setFinaleSeen(BookId.RUT)
        runCurrent()

        // Then
        assertEquals(countWhenTurnedOff, models.size)
    }

    @Test
    fun `GIVEN the animations setting still loading WHEN observing THEN shows the cover still`() = runTest {
        // Given
        prepareScenario(areAnimationsEnabled = null)

        // When
        val models = observe(halfReadRuth)

        // Then
        assertEquals(halfReadRuthModel.copy(areAnimationsEnabled = false), models.last())
    }

    @Test
    fun `GIVEN covers not downloaded yet WHEN observing THEN has the cover without passages`() = runTest {
        // Given
        prepareScenario(verses = null)

        // When
        val models = observe(halfReadRuth)

        // Then
        assertEquals(halfReadRuthModel.copy(passages = emptyList()), models.last())
    }

    @Test
    fun `GIVEN a finished book with its finale not seen WHEN observing THEN gives nothing of the finale away`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val models = observe(finishedRuth)

            // Then
            assertEquals(finishedCover, models.last().cover)
            assertEquals(listOf("3:15–17"), models.last().references())
        }

    @Test
    fun `GIVEN a finished book WHEN its finale is seen THEN shows the finale and adds its passage`() = runTest {
        // Given
        prepareScenario()
        val models = observe(finishedRuth)

        // When
        sources.setFinaleSeen(BookId.RUT)
        runCurrent()

        // Then
        assertEquals(seenCover, models.last().cover)
        assertEquals(listOf("3:15–17", "4:17–22"), models.last().references())
    }

    @Test
    fun `GIVEN the finale of another book seen WHEN observing THEN keeps the finale of this one hidden`() = runTest {
        // Given
        prepareScenario(seenCompletions = mapOf(BookId.AMO to COMPLETED_AT))

        // When
        val models = observe(finishedRuth)

        // Then
        assertEquals(finishedCover, models.last().cover)
    }

    @Test
    fun `GIVEN the animations switched off WHEN the person switches them on THEN follows the switch`() = runTest {
        // Given
        prepareScenario(areAnimationsEnabled = false)
        val models = observe(halfReadRuth)
        val modelBefore = models.last()

        // When
        sources.animationsEnabled.value = true
        runCurrent()

        // Then
        assertEquals(halfReadRuthModel.copy(areAnimationsEnabled = false), modelBefore)
        assertEquals(halfReadRuthModel, models.last())
    }

    @Test
    fun `GIVEN three passages of one verse WHEN observing THEN writes each as chapter and verse in order`() = runTest {
        // Given
        val scene = listOf(1 to 1, 5 to 8, 5 to 24).map { (chapterNumber, verse) ->
            coverVerses(
                chapterNumber = chapterNumber,
                verses = verse..verse,
            )
        }
        prepareScenario(
            verses = BookCoverVerses(
                scene = scene,
                finale = emptyList(),
            ),
        )

        // When
        val models = observe(
            book(
                id = BookId.AMO,
                chaptersRead = List(9) { false },
            ),
        )

        // Then
        assertEquals(listOf("1:1", "5:8", "5:24"), models.last().references())
    }

    @Test
    fun `GIVEN a book of a single chapter WHEN observing THEN its reference still names the chapter`() = runTest {
        // Given
        val scene = coverVerses(
            chapterNumber = 1,
            verses = 3..4,
        )
        prepareScenario(
            verses = BookCoverVerses(
                scene = listOf(scene),
                finale = emptyList(),
            ),
        )

        // When
        val models = observe(
            book(
                id = BookId.OBA,
                chaptersRead = listOf(false),
            ),
        )

        // Then
        assertEquals(listOf("1:3–4"), models.last().references())
    }

    @Test
    fun `GIVEN a finished book WHEN its finale is seen THEN tells the finale from waiting to seen`() = runTest {
        // Given
        prepareScenario()
        val models = observe(finishedRuth)
        val finaleBefore = models.last().finale

        // When
        sources.setFinaleSeen(BookId.RUT)
        runCurrent()

        // Then
        assertEquals(BookFinaleState.WAITING_TO_BE_SEEN, finaleBefore)
        assertEquals(BookFinaleState.SEEN, models.last().finale)
    }

    @Test
    fun `GIVEN the animations setting answered WHEN the page can play THEN follows the page`() = runTest {
        // Given
        prepareScenario()
        val answers = observeCanPlayFinale()

        // When
        sources.bookFinales.canPlay.value = true
        runCurrent()

        // Then
        assertEquals(listOf(null, false, true), answers.distinct())
    }

    @Test
    fun `GIVEN the animations setting still loading WHEN the page can play THEN the finale still can not`() = runTest {
        // Given
        prepareScenario(areAnimationsEnabled = null)
        val answers = observeCanPlayFinale()

        // When
        sources.bookFinales.canPlay.value = true
        runCurrent()

        // Then
        assertEquals(false, answers.last())
    }

    @Test
    fun `GIVEN a page that can play WHEN the animations setting answers off THEN the finale can play`() = runTest {
        // Given
        prepareScenario(areAnimationsEnabled = null)
        sources.bookFinales.canPlay.value = true
        val answers = observeCanPlayFinale()

        // When
        sources.animationsEnabled.value = false
        runCurrent()

        // Then
        assertEquals(true, answers.last())
    }

    @Test
    fun `GIVEN the flag off WHEN the page can play THEN tells nothing of a finale`() = runTest {
        // Given
        prepareScenario(areCoversEnabled = false)
        val answers = observeCanPlayFinale()

        // When
        sources.bookFinales.canPlay.value = true
        runCurrent()

        // Then
        assertEquals(listOf<Boolean?>(null), answers)
    }

    private fun BookDetailsCoverModel.references(): List<String> = passages.map(CoverPassageModel::reference)

    // Every cover the page gets, the later ones too, as it keeps observing until the test ends.
    private fun TestScope.observe(book: BookDataModel): List<BookDetailsCoverModel> {
        val models = mutableListOf<BookDetailsCoverModel>()
        backgroundScope.launch {
            covers.observeSources(BookDetailsNavRoute(book.id.name)).collect { sources ->
                models += covers.createCover(
                    book = book,
                    sources = sources,
                )
            }
        }
        runCurrent()
        return models
    }

    // Null stands for no cover at all.
    private fun TestScope.observeCanPlayFinale(): List<Boolean?> {
        val answers = mutableListOf<Boolean?>()
        backgroundScope.launch {
            covers.observeSources(BookDetailsNavRoute(BookId.RUT.name)).collect { sources ->
                answers += sources?.canPlayFinale
            }
        }
        runCurrent()
        return answers
    }

    private fun prepareScenario(
        areCoversEnabled: Boolean? = true,
        areAnimationsEnabled: Boolean? = true,
        seenCompletions: Map<BookId, Long> = emptyMap(),
        verses: BookCoverVerses? = ruthVerses,
    ) {
        sources = FakeCoverSources(
            areCoversEnabled = areCoversEnabled,
            areAnimationsEnabled = areAnimationsEnabled,
            seenCompletions = seenCompletions,
            verses = verses,
        )
        covers = sources.createCovers()
    }
}
