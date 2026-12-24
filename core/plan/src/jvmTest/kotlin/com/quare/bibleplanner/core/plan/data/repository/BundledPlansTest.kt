package com.quare.bibleplanner.core.plan.data.repository

import com.quare.bibleplanner.core.books.data.datasource.BooksLocalDataSource
import com.quare.bibleplanner.core.books.data.mapper.FileNameToBookIdMapper
import com.quare.bibleplanner.core.books.data.provider.BookMapsProvider
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.data.datasource.PlanLocalDataSource
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper
import com.quare.bibleplanner.core.plan.data.mapper.ReadingPlanPreferenceMapperImpl
import com.quare.bibleplanner.core.plan.data.mapper.WeekPlanDtoToModelMapper
import com.quare.bibleplanner.core.plan.fake.InMemoryPreferencesDataStore
import com.quare.bibleplanner.core.provider.room.testing.FakeSyncedPreferenceDao
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

internal class BundledPlansTest {
    private val bookMapsProvider = BookMapsProvider()

    // Why: a new repeat usually took the place of the passage the day meant; these ones leave nothing unscheduled.
    private val knownRepeatedChapters = setOf(
        "CHRONOLOGICAL PSA 71",
        "CHRONOLOGICAL SECOND_CH 29",
        "CHRONOLOGICAL SECOND_CH 30",
        "BOOKS FIRST_JN 1",
    )
    private lateinit var planLocalDataSource: PlanLocalDataSource
    private lateinit var repository: PlanRepositoryImpl

    @BeforeTest
    fun setUp() {
        planLocalDataSource = PlanLocalDataSource(InMemoryPreferencesDataStore())
        repository = PlanRepositoryImpl(
            planLocalDataSource = planLocalDataSource,
            weekPlanDtoToModelMapper = WeekPlanDtoToModelMapper(
                bookMapsProvider = bookMapsProvider,
                chaptersRangeMapper = ChaptersRangeMapper(),
            ),
            localDateTimeProvider = LocalDateTimeProvider { error("Unexpected call") },
            readingPlanPreferenceMapper = ReadingPlanPreferenceMapperImpl(),
            syncedPreferenceDao = FakeSyncedPreferenceDao(emptyMap()),
            currentTimestampProvider = CurrentTimestampProvider { error("Unexpected call") },
        )
    }

    @Test
    fun `GIVEN every bundled plan WHEN loading each THEN returns its 52 weeks in order`() = runTest {
        // When
        val weekNumbersByPlan = ReadingPlanType.entries.map { type -> repository.getPlans(type).map { it.number } }

        // Then
        assertEquals(List(2) { (1..52).toList() }, weekNumbersByPlan)
    }

    @Test
    fun `GIVEN the books order plan WHEN loading it THEN starts with Genesis and ends with Revelation`() = runTest {
        // When
        val weeks = repository.getPlans(ReadingPlanType.BOOKS)

        // Then
        assertEquals(
            BookId.GEN,
            weeks
                .first()
                .days
                .first()
                .passages
                .first()
                .bookId,
        )
        assertEquals(
            BookId.REV,
            weeks
                .last()
                .days
                .last()
                .passages
                .last()
                .bookId,
        )
    }

    @Test
    fun `GIVEN every bundled plan WHEN loading each THEN every day schedules at least one passage`() = runTest {
        // When
        val days = ReadingPlanType.entries.flatMap { type -> repository.getPlans(type).flatMap { it.days } }

        // Then
        assertTrue(days.all { it.passages.isNotEmpty() })
    }

    @Test
    fun `GIVEN every bundled plan WHEN loading each THEN every book name is a known book`() = runTest {
        // When
        val unknownBookNames = ReadingPlanType.entries
            .flatMap { type ->
                planLocalDataSource.getPlans(type).flatMap { week ->
                    week.days.flatMap { day ->
                        day.books
                            .filter { book -> bookMapsProvider.bookMaps.none { book.name in it } }
                            .map { book -> "$type week ${week.week} day ${day.day}: ${book.name}" }
                    }
                }
            }

        // Then
        assertEquals(emptyList(), unknownBookNames)
    }

    @Test
    fun `GIVEN every bundled plan WHEN loading each THEN no passage ends before it starts`() = runTest {
        // When
        val invertedPassages = getLabeledPassages()
            .filter { (_, passage) ->
                passage.hasInvertedChapters() || passage.chapters.any { it.hasInvertedVerses() }
            }.map { (label, _) -> label }

        // Then
        assertEquals(emptyList(), invertedPassages)
    }

    @Test
    fun `GIVEN every bundled plan WHEN loading each THEN every passage exists in its book`() = runTest {
        // Given
        val verseCounts = getVerseCounts()

        // When
        val unknownPassages = getLabeledPassages()
            .filter { (_, passage) ->
                passage.chapters.any { chapter ->
                    val lastVerse = verseCounts[chapter.bookId to chapter.number] ?: 0
                    val verses = listOf(chapter.startVerse ?: 1, chapter.endVerse ?: lastVerse)
                    verses.any { it !in 1..lastVerse }
                }
            }.map { (label, _) -> label }

        // Then
        assertEquals(emptyList(), unknownPassages)
    }

    @Test
    fun `GIVEN every bundled plan WHEN loading each THEN schedules every verse`() = runTest {
        // Given
        val verseCounts = getVerseCounts()

        // When
        val unscheduledByChapter = ReadingPlanType.entries.flatMap { type ->
            val scheduledVerses = getScheduledVerses(
                type = type,
                verseCounts = verseCounts,
            )
            verseCounts.mapNotNull { (chapter, lastVerse) ->
                val missingVerses = (1..lastVerse).filterNot { it in scheduledVerses[chapter].orEmpty() }
                val (bookId, number) = chapter
                "$type $bookId $number: $missingVerses".takeIf { missingVerses.isNotEmpty() }
            }
        }

        // Then
        assertEquals(emptyList(), unscheduledByChapter)
    }

    @Test
    fun `GIVEN every bundled plan WHEN loading each THEN repeats no verse but the known chapters`() = runTest {
        // Given
        val verseCounts = getVerseCounts()

        // When
        val repeatedChapters = ReadingPlanType.entries.flatMap { type ->
            getScheduledVerses(
                type = type,
                verseCounts = verseCounts,
            ).filterValues { verses -> verses.size > verses.toSet().size }
                .map { (chapter, _) -> "$type ${chapter.first} ${chapter.second}" }
        }

        // Then
        assertEquals(knownRepeatedChapters, repeatedChapters.toSet())
    }

    @Test
    fun `GIVEN a plan already loaded WHEN loading it again THEN reuses the cached weeks`() = runTest {
        // Given
        val first = repository.getPlans(ReadingPlanType.CHRONOLOGICAL)

        // When
        val second = repository.getPlans(ReadingPlanType.CHRONOLOGICAL)

        // Then
        assertSame(first, second)
    }

    private suspend fun getVerseCounts(): Map<Pair<BookId, Int>, Int> =
        BooksLocalDataSource(FileNameToBookIdMapper(bookMapsProvider))
            .getBooks()
            .flatMap { book -> book.chapters.map { chapter -> (book.id to chapter.number) to chapter.verses.size } }
            .toMap()

    private suspend fun getScheduledVerses(
        type: ReadingPlanType,
        verseCounts: Map<Pair<BookId, Int>, Int>,
    ): Map<Pair<BookId, Int>, List<Int>> = repository
        .getPlans(type)
        .flatMap { week -> week.days.flatMap { it.passages } }
        .flatMap { passage ->
            passage.chapters
                .map { chapter ->
                    val key = chapter.bookId to chapter.number
                    key to ((chapter.startVerse ?: 1)..(chapter.endVerse ?: verseCounts.getValue(key)))
                }.ifEmpty {
                    verseCounts
                        .filterKeys { (bookId, _) -> bookId == passage.bookId }
                        .map { (key, lastVerse) -> key to (1..lastVerse) }
                }
        }.groupBy(
            keySelector = { (key, _) -> key },
            valueTransform = { (_, verses) -> verses },
        ).mapValues { (_, ranges) -> ranges.flatten() }

    private suspend fun getLabeledPassages(): List<Pair<String, PassageModel>> = ReadingPlanType.entries
        .flatMap { type ->
            repository.getPlans(type).flatMap { week ->
                week.days.flatMap { day ->
                    day.passages.mapIndexed { index, passage ->
                        val location = "$type week ${week.number} day ${day.number} passage ${index + 1}"
                        "$location: ${passage.bookId} ${passage.chapterRanges}" to passage
                    }
                }
            }
        }

    // Why: chapters out of order map to no chapters, which only a whole book, with no ranges, should have.
    private fun PassageModel.hasInvertedChapters(): Boolean = chapters.isEmpty() && chapterRanges != null

    private fun ChapterModel.hasInvertedVerses(): Boolean {
        val firstVerse = startVerse ?: return false
        val lastVerse = endVerse ?: return false
        return firstVerse > lastVerse
    }
}
