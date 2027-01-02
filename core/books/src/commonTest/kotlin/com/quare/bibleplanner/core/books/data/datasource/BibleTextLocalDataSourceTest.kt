package com.quare.bibleplanner.core.books.data.datasource

import com.quare.bibleplanner.core.books.data.dto.SyncChapterDto
import com.quare.bibleplanner.core.books.data.dto.SyncVerseDto
import com.quare.bibleplanner.core.books.fake.FakeReadingDatabase
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class BibleTextLocalDataSourceTest {
    private lateinit var database: FakeReadingDatabase
    private lateinit var dataSource: BibleTextLocalDataSource

    @BeforeTest
    fun setUp() {
        database = FakeReadingDatabase()
        database.seedBook(
            bookId = BookId.GEN,
            versesPerChapter = listOf(2, 2, 2),
        )
        dataSource = BibleTextLocalDataSource(database.verseDao)
    }

    @Test
    fun `GIVEN chapters stored for two versions WHEN asking for one version THEN reports only its chapters`() =
        runTest {
            // Given
            storeText(
                versionId = ACF,
                chapterNumber = 1,
            )
            storeText(
                versionId = KJV,
                chapterNumber = 2,
            )

            // When
            val storedChapterIds = dataSource.getStoredChapterIds(
                versionId = ACF,
                chapterIds = listOf(chapterId(1), chapterId(2), chapterId(3)),
            )

            // Then
            assertEquals(
                expected = setOf(chapterId(1)),
                actual = storedChapterIds,
            )
        }

    @Test
    fun `GIVEN a stored chapter WHEN asking for other chapters THEN leaves it out`() = runTest {
        // Given
        storeText(
            versionId = ACF,
            chapterNumber = 1,
        )

        // When
        val storedChapterIds = dataSource.getStoredChapterIds(
            versionId = ACF,
            chapterIds = listOf(chapterId(2)),
        )

        // Then
        assertTrue(storedChapterIds.isEmpty())
    }

    @Test
    fun `GIVEN the text of two chapters WHEN saving them THEN stores every verse of each and returns the total`() =
        runTest {
            // Given
            val chaptersById = mapOf(
                chapterId(1) to chapter(
                    number = 1,
                    verses = listOf(
                        SyncVerseDto(
                            number = 1,
                            text = "In the beginning",
                            heading = "The creation",
                        ),
                        SyncVerseDto(
                            number = 2,
                            text = "And the earth was without form",
                            heading = null,
                        ),
                    ),
                ),
                chapterId(2) to chapter(
                    number = 2,
                    verses = listOf(
                        SyncVerseDto(
                            number = 1,
                            text = "Thus the heavens were finished",
                            heading = null,
                        ),
                    ),
                ),
            )

            // When
            val savedTexts = dataSource.saveChapters(
                versionId = ACF,
                chaptersById = chaptersById,
            )

            // Then
            assertEquals(
                expected = 3,
                actual = savedTexts,
            )
            assertEquals(
                expected = listOf(
                    VerseTextEntity(
                        id = 0,
                        verseId = verseId(
                            chapterNumber = 1,
                            verseNumber = 1,
                        ),
                        bibleVersionId = ACF,
                        text = "In the beginning",
                        heading = "The creation",
                    ),
                    VerseTextEntity(
                        id = 0,
                        verseId = verseId(
                            chapterNumber = 1,
                            verseNumber = 2,
                        ),
                        bibleVersionId = ACF,
                        text = "And the earth was without form",
                        heading = null,
                    ),
                    VerseTextEntity(
                        id = 0,
                        verseId = verseId(
                            chapterNumber = 2,
                            verseNumber = 1,
                        ),
                        bibleVersionId = ACF,
                        text = "Thus the heavens were finished",
                        heading = null,
                    ),
                ),
                actual = database.verseTexts,
            )
        }

    @Test
    fun `GIVEN a verse the app does not know WHEN saving its chapter THEN skips it and leaves it out of the count`() =
        runTest {
            // Given
            val chapterText = chapter(
                number = 1,
                verses = listOf(
                    SyncVerseDto(
                        number = 2,
                        text = "Known",
                        heading = null,
                    ),
                    SyncVerseDto(
                        number = 99,
                        text = "Unknown",
                        heading = null,
                    ),
                ),
            )

            // When
            val savedTexts = dataSource.saveChapters(
                versionId = ACF,
                chaptersById = mapOf(chapterId(1) to chapterText),
            )

            // Then
            assertEquals(
                expected = 1,
                actual = savedTexts,
            )
            assertEquals(
                expected = listOf("Known"),
                actual = database.verseTexts.map { it.text },
            )
        }

    @Test
    fun `GIVEN a stored chapter WHEN its new file has no verse the app knows THEN keeps the text it had`() = runTest {
        // Given
        storeText(
            versionId = ACF,
            chapterNumber = 1,
        )

        // When
        dataSource.saveChapters(
            versionId = ACF,
            chaptersById = mapOf(
                chapterId(1) to chapter(
                    number = 1,
                    verses = emptyList(),
                ),
                chapterId(2) to chapter(
                    number = 2,
                    verses = listOf(
                        SyncVerseDto(
                            number = 1,
                            text = "New text",
                            heading = null,
                        ),
                    ),
                ),
            ),
        )

        // Then
        assertEquals(
            expected = listOf("Stored text", "New text"),
            actual = database.verseTexts.map { it.text },
        )
    }

    @Test
    fun `GIVEN no chapters WHEN saving THEN stores nothing and returns zero`() = runTest {
        // Given
        val chaptersById = emptyMap<Long, SyncChapterDto>()

        // When
        val savedTexts = dataSource.saveChapters(
            versionId = ACF,
            chaptersById = chaptersById,
        )

        // Then
        assertEquals(
            expected = 0,
            actual = savedTexts,
        )
        assertTrue(database.verseTexts.isEmpty())
    }

    private fun chapter(
        number: Int,
        verses: List<SyncVerseDto>,
    ): SyncChapterDto = SyncChapterDto(
        chapter = number,
        verses = verses,
    )

    private fun chapterId(chapterNumber: Int): Long = database
        .chapter(
            bookId = BookId.GEN,
            chapterNumber = chapterNumber,
        ).id

    private fun verseId(
        chapterNumber: Int,
        verseNumber: Int,
    ): Long = database.verses.first { it.chapterId == chapterId(chapterNumber) && it.number == verseNumber }.id

    private fun storeText(
        versionId: String,
        chapterNumber: Int,
    ) {
        database.verseTexts += VerseTextEntity(
            id = 0,
            verseId = verseId(
                chapterNumber = chapterNumber,
                verseNumber = 1,
            ),
            bibleVersionId = versionId,
            text = "Stored text",
            heading = null,
        )
    }

    private companion object {
        const val ACF = "ACF"
        const val KJV = "KJV"
    }
}
