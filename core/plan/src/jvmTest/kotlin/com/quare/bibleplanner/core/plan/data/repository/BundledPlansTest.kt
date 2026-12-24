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
    private lateinit var repository: PlanRepositoryImpl

    @BeforeTest
    fun setUp() {
        repository = PlanRepositoryImpl(
            planLocalDataSource = PlanLocalDataSource(InMemoryPreferencesDataStore()),
            weekPlanDtoToModelMapper = WeekPlanDtoToModelMapper(
                bookMapsProvider = BookMapsProvider(),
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
    fun `GIVEN every bundled plan WHEN loading each THEN no passage ends before it starts`() = runTest {
        // When
        val invertedPassages = getLabeledPassages().filterValues { passage ->
            passage.hasInvertedChapters() || passage.chapters.any { it.hasInvertedVerses() }
        }

        // Then
        assertEquals(emptySet(), invertedPassages.keys)
    }

    @Test
    fun `GIVEN every bundled plan WHEN loading each THEN every passage exists in its book`() = runTest {
        // Given
        val verseCounts = BooksLocalDataSource(FileNameToBookIdMapper(BookMapsProvider()))
            .getBooks()
            .flatMap { book -> book.chapters.map { chapter -> (book.id to chapter.number) to chapter.verses.size } }
            .toMap()

        // When
        val unknownPassages = getLabeledPassages().filterValues { passage ->
            passage.chapters.any { chapter ->
                val lastVerse = verseCounts[chapter.bookId to chapter.number] ?: 0
                val verses = listOf(chapter.startVerse ?: 1, chapter.endVerse ?: lastVerse)
                verses.any { it !in 1..lastVerse }
            }
        }

        // Then
        assertEquals(emptySet(), unknownPassages.keys)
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

    private suspend fun getLabeledPassages(): Map<String, PassageModel> = ReadingPlanType.entries
        .flatMap { type ->
            repository.getPlans(type).flatMap { week ->
                week.days.flatMap { day ->
                    day.passages.mapIndexed { index, passage ->
                        val location = "$type week ${week.number} day ${day.number} passage ${index + 1}"
                        "$location: ${passage.bookId} ${passage.chapterRanges}" to passage
                    }
                }
            }
        }.toMap()

    // Why: chapters out of order map to no chapters, which only a whole book, with no ranges, should have.
    private fun PassageModel.hasInvertedChapters(): Boolean = chapters.isEmpty() && chapterRanges != null

    private fun ChapterModel.hasInvertedVerses(): Boolean {
        val firstVerse = startVerse ?: return false
        val lastVerse = endVerse ?: return false
        return firstVerse > lastVerse
    }
}
