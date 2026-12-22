package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightDao
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRangeDao
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.TEXT
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.chapter
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.row
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseHighlight
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseRef
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.yellow
import com.quare.bibleplanner.core.verseannotations.fake.VerseHighlightRangeRepositoryFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class VerseHighlightRangeRepositoryReadTest {
    private lateinit var repository: VerseHighlightRangeRepositoryImpl
    private lateinit var rangeDao: FakeVerseHighlightRangeDao

    @Test
    fun `GIVEN ranges in several chapters WHEN observing one THEN emits its ranges by verse`() = runTest {
        // Given
        prepareScenario(
            initialRows = listOf(
                row("Deus"),
                row("os céus"),
                row(
                    quote = "criou",
                    verseNumber = 2,
                ),
                row(
                    quote = "terra",
                    chapterRef = chapter.copy(chapterNumber = 2),
                ),
            ),
        )

        // When
        val phrases = repository.observeChapterPhrases(chapter).first()

        // Then
        assertEquals(
            expected = listOf(
                VersePhraseHighlights(
                    ref = verseRef(1),
                    ranges = listOf(range("Deus"), range("os céus")),
                    displacedHighlight = null,
                ),
                VersePhraseHighlights(
                    ref = verseRef(2),
                    ranges = listOf(
                        range(
                            quote = "criou",
                            verseNumber = 2,
                        ),
                    ),
                    displacedHighlight = null,
                ),
            ),
            actual = phrases,
        )
    }

    @Test
    fun `GIVEN ranges in two versions WHEN observing one THEN emits the ranges of all its chapters only`() = runTest {
        // Given
        val otherChapter = chapter.copy(chapterNumber = 2)
        prepareScenario(
            initialRows = listOf(
                row("Deus"),
                row(
                    quote = "terra",
                    chapterRef = otherChapter,
                ),
                row(
                    quote = "criou",
                    chapterRef = chapter.copy(bibleVersionId = "WEB"),
                ),
            ),
        )

        // When
        val phrases = repository.observeVersionPhrases("ACF").first()

        // Then
        assertEquals(
            expected = setOf(
                verseRef(1),
                verseRef(1).copy(chapter = otherChapter),
            ),
            actual = phrases.map { it.ref }.toSet(),
        )
    }

    @Test
    fun `GIVEN an unrelated text that changes WHEN observing a chapter THEN does not emit the same ranges again`() =
        runTest {
            // Given
            prepareScenario(initialRows = listOf(row("Deus")))
            val emissions = mutableListOf<List<VersePhraseHighlights>>()
            backgroundScope.launch { repository.observeChapterPhrases(chapter).collect(emissions::add) }
            runCurrent()

            // When
            rangeDao.texts.value += verseRef(9) to "Outro texto."
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = emissions.size,
            )
        }

    @Test
    fun `GIVEN a version update that changes the text WHEN observing a chapter THEN the range colors the verse`() =
        runTest {
            // Given
            prepareScenario(initialRows = listOf(row("Deus")))
            val emissions = mutableListOf<List<VersePhraseHighlights>>()
            backgroundScope.launch { repository.observeChapterPhrases(chapter).collect(emissions::add) }
            runCurrent()

            // When
            rangeDao.texts.value += verseRef(1) to "No começo, Deus criou os céus e a terra."
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    VersePhraseHighlights(
                        ref = verseRef(1),
                        ranges = emptyList(),
                        displacedHighlight = verseHighlight(yellow),
                    ),
                ),
                actual = emissions.last(),
            )
        }

    @Test
    fun `GIVEN a version that is not downloaded WHEN getting the phrases THEN takes the ranges as written`() = runTest {
        // Given
        prepareScenario(
            initialRows = listOf(row("Deus")),
            initialTexts = emptyMap(),
        )

        // When
        val phrases = repository.loadPhrases(listOf(verseRef(1)))

        // Then
        assertEquals(
            expected = listOf(range("Deus")),
            actual = phrases[verseRef(1)]?.ranges,
        )
    }

    @Test
    fun `GIVEN removed ranges and verses without any WHEN getting the phrases THEN leaves those verses out`() =
        runTest {
            // Given
            prepareScenario(
                initialRows = listOf(
                    row("Deus"),
                    row(
                        quote = "Deus",
                        color = null,
                        verseNumber = 2,
                    ),
                ),
            )

            // When
            val phrases = repository.loadPhrases(listOf(verseRef(1), verseRef(2), verseRef(3)))

            // Then
            assertEquals(
                expected = setOf(verseRef(1)),
                actual = phrases.keys,
            )
        }

    @Test
    fun `GIVEN a range in a color this version does not know WHEN getting the phrases THEN does not show it`() =
        runTest {
            // Given
            prepareScenario(
                initialRows = listOf(
                    row("Deus"),
                    row(
                        quote = "terra",
                        color = "gradient-1",
                    ),
                ),
            )

            // When
            val phrases = repository.loadPhrases(listOf(verseRef(1)))

            // Then
            assertEquals(
                expected = mapOf(
                    verseRef(1) to VersePhraseHighlights(
                        ref = verseRef(1),
                        ranges = listOf(range("Deus")),
                        displacedHighlight = null,
                    ),
                ),
                actual = phrases,
            )
        }

    @Test
    fun `GIVEN rows of two devices that overlap WHEN getting the phrases THEN the newest wins the overlap`() = runTest {
        // Given
        prepareScenario(
            initialRows = listOf(
                row(
                    quote = "criou os",
                    updatedAt = 200L,
                ),
                row(
                    quote = "Deus criou",
                    color = green.key,
                ),
            ),
        )

        // When
        val phrases = repository.loadPhrases(listOf(verseRef(1)))

        // Then
        assertEquals(
            expected = listOf(
                range(
                    quote = "Deus",
                    color = green,
                ),
                range(
                    quote = "criou os",
                    updatedAt = 200L,
                ),
            ),
            actual = phrases[verseRef(1)]?.ranges,
        )
    }

    @Test
    fun `GIVEN the texts of a chapter WHEN getting those of some verses THEN returns them exactly as stored`() =
        runTest {
            // Given
            prepareScenario(
                initialTexts = mapOf(
                    verseRef(1) to TEXT,
                    verseRef(2) to "  E a terra ",
                    verseRef(4) to "E viu Deus",
                    verseRef(5) to "E Deus chamou",
                ),
            )

            // When
            val texts = repository.loadVerseTexts(
                chapter = chapter,
                verseNumbers = 2..4,
            )

            // Then
            assertEquals(
                expected = mapOf(
                    2 to "  E a terra ",
                    4 to "E viu Deus",
                ),
                actual = texts,
            )
        }

    private fun prepareScenario(
        initialRows: List<VerseHighlightRangeRow> = emptyList(),
        initialTexts: Map<VerseRef, String> = mapOf(
            verseRef(1) to TEXT,
            verseRef(2) to TEXT,
        ),
    ) {
        rangeDao = FakeVerseHighlightRangeDao(
            initialRows = initialRows,
            initialTexts = initialTexts,
        )
        repository = VerseHighlightRangeRepositoryFactory(
            rangeDao = rangeDao,
            highlightDao = FakeVerseHighlightDao(),
        ).create(NOW)
    }

    private companion object {
        const val NOW = 5_000L
    }
}
