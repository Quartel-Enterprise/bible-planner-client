package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity
import com.quare.bibleplanner.core.provider.room.relation.PendingVerseRead
import com.quare.bibleplanner.core.provider.room.relation.VersionChapterCount
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BibleContentDaosTest {
    private lateinit var database: AppDatabase

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN a book with chapters and verses WHEN reading it THEN nests its chapters and verses`() = runTest {
        // Given
        seedGenesisChapterOne()

        // When
        val book = database.bookDao().getBookWithChaptersById(BOOK_ID)

        // Then
        assertEquals(
            expected = BookEntity(
                id = BOOK_ID,
                favoriteUpdatedAt = null,
                isFavoritePendingSync = false,
                isRead = false,
                isFavorite = false,
            ),
            actual = book?.book,
        )
        assertEquals(
            expected = listOf(1, 2),
            actual = book
                ?.chapters
                ?.single()
                ?.verses
                ?.map { it.number },
        )
    }

    @Test
    fun `GIVEN a downloaded version WHEN reading it THEN keeps its download status`() = runTest {
        // Given
        val version = BibleVersionEntity(
            id = VERSION_ID,
            status = DownloadStatus.PAUSED,
            totalChapters = 1189,
            contentVersion = "1.0.0",
        )
        database.bibleVersionDao().insertVersion(version)

        // When
        val stored = database.bibleVersionDao().getVersionById(VERSION_ID)

        // Then
        assertEquals(
            expected = version,
            actual = stored,
        )
    }

    @Test
    fun `GIVEN verse texts WHEN reading the verses THEN attaches each text and counts the downloaded chapters`() =
        runTest {
            // Given
            val verseIds = seedGenesisChapterOne()
            database.bibleVersionDao().insertVersion(
                BibleVersionEntity(
                    id = VERSION_ID,
                    status = DownloadStatus.DONE,
                    totalChapters = 1189,
                    contentVersion = "",
                ),
            )
            database.verseDao().upsertVerseTexts(
                listOf(
                    VerseTextEntity(
                        verseId = verseIds.first(),
                        bibleVersionId = VERSION_ID,
                        text = "In the beginning",
                        id = 0,
                        heading = null,
                    ),
                ),
            )

            // When
            val verses = database.verseDao().getVersesWithTextsByChapterId(CHAPTER_ID)

            // Then
            assertEquals(
                expected = listOf(listOf("In the beginning"), emptyList()),
                actual = verses.map { verse -> verse.texts.map { it.text } },
            )
            assertEquals(
                expected = listOf(
                    VersionChapterCount(
                        bibleVersionId = VERSION_ID,
                        downloadedChapters = 1,
                    ),
                ),
                actual = database.verseDao().getDownloadedChaptersPerVersion(),
            )
        }

    @Test
    fun `GIVEN a version with verse texts WHEN inserting it again THEN keeps its texts and its status`() = runTest {
        // Given
        val verseIds = seedGenesisChapterOne()
        val version = BibleVersionEntity(
            id = VERSION_ID,
            status = DownloadStatus.PAUSED,
            totalChapters = 1189,
            contentVersion = "1.0.0",
        )
        database.bibleVersionDao().insertVersion(version)
        database.verseDao().upsertVerseTexts(
            listOf(
                VerseTextEntity(
                    verseId = verseIds.first(),
                    bibleVersionId = VERSION_ID,
                    text = "In the beginning",
                    id = 0,
                    heading = null,
                ),
            ),
        )

        // When
        database.bibleVersionDao().insertVersion(version.copy(status = DownloadStatus.NOT_STARTED))

        // Then
        assertEquals(
            expected = version,
            actual = database.bibleVersionDao().getVersionById(VERSION_ID),
        )
        assertEquals(
            expected = 1,
            actual = database.verseDao().countChaptersWithVersesByVersion(VERSION_ID),
        )
    }

    @Test
    fun `GIVEN a downloaded version WHEN marking its chapters outdated THEN keeps the text but not as downloaded`() =
        runTest {
            // Given
            seedDownloadedVersion()

            // When
            database.verseDao().markChaptersOutdated(VERSION_ID)

            // Then
            assertEquals(
                expected = listOf("Old one", "Old two"),
                actual = loadStoredTexts(),
            )
            assertEquals(
                expected = 2,
                actual = database.verseDao().countVersesByChapterAndVersion(
                    chapterId = CHAPTER_ID,
                    versionId = VERSION_ID,
                ),
            )
            assertEquals(
                expected = 0,
                actual = database.verseDao().countChaptersWithVersesByVersion(VERSION_ID),
            )
            assertEquals(
                expected = emptyList(),
                actual = database.verseDao().getDownloadedChaptersPerVersion(),
            )
            assertEquals(
                expected = emptyList(),
                actual = database.verseDao().getDownloadedChapterIds(
                    versionId = VERSION_ID,
                    chapterIds = listOf(CHAPTER_ID),
                ),
            )
        }

    @Test
    fun `GIVEN an outdated chapter WHEN its new text arrives THEN replaces every old verse and counts it again`() =
        runTest {
            // Given
            val verseIds = seedDownloadedVersion()
            database.verseDao().markChaptersOutdated(VERSION_ID)

            // When
            database.verseDao().replaceChapterTexts(
                versionId = VERSION_ID,
                chapterIds = listOf(CHAPTER_ID),
                verseTexts = listOf(
                    verseText(
                        verseId = verseIds.first(),
                        text = "New one",
                    ),
                ),
            )

            // Then
            assertEquals(
                expected = listOf("New one"),
                actual = loadStoredTexts(),
            )
            assertEquals(
                expected = 1,
                actual = database.verseDao().countChaptersWithVersesByVersion(VERSION_ID),
            )
            assertEquals(
                expected = listOf(CHAPTER_ID),
                actual = database.verseDao().getDownloadedChapterIds(
                    versionId = VERSION_ID,
                    chapterIds = listOf(CHAPTER_ID),
                ),
            )
        }

    @Test
    fun `GIVEN an update halfway WHEN counting chapters THEN misses only the ones of that version not replaced yet`() =
        runTest {
            // Given
            val genesisOneVerseIds = seedDownloadedVersion()
            database.chapterDao().insertChapter(
                ChapterEntity(
                    id = SECOND_CHAPTER_ID,
                    number = 2,
                    bookId = BOOK_ID,
                    isRead = false,
                    readUpdatedAt = null,
                    isReadPendingSync = false,
                ),
            )
            val secondChapterVerseId = database
                .verseDao()
                .upsertVerses(
                    listOf(
                        VerseEntity(
                            id = 0,
                            number = 1,
                            chapterId = SECOND_CHAPTER_ID,
                            isRead = false,
                            readUpdatedAt = null,
                            isReadPendingSync = false,
                        ),
                    ),
                ).single()
            database.bibleVersionDao().insertVersion(
                BibleVersionEntity(
                    id = OTHER_VERSION_ID,
                    status = DownloadStatus.DONE,
                    totalChapters = 1189,
                    contentVersion = "1.0.0",
                ),
            )
            val secondChapterText = verseText(
                verseId = secondChapterVerseId,
                text = "Old second chapter",
            )
            database.verseDao().upsertVerseTexts(
                listOf(secondChapterText, secondChapterText.copy(bibleVersionId = OTHER_VERSION_ID)),
            )
            database.verseDao().markChaptersOutdated(VERSION_ID)

            // When
            database.verseDao().replaceChapterTexts(
                versionId = VERSION_ID,
                chapterIds = listOf(CHAPTER_ID),
                verseTexts = listOf(
                    verseText(
                        verseId = genesisOneVerseIds.first(),
                        text = "New one",
                    ),
                ),
            )

            // Then
            assertEquals(
                expected = listOf(CHAPTER_ID),
                actual = database.verseDao().getDownloadedChapterIds(
                    versionId = VERSION_ID,
                    chapterIds = listOf(CHAPTER_ID, SECOND_CHAPTER_ID),
                ),
            )
            assertEquals(
                expected = mapOf(VERSION_ID to 1, OTHER_VERSION_ID to 1),
                actual = database
                    .verseDao()
                    .getDownloadedChaptersPerVersion()
                    .associate { it.bibleVersionId to it.downloadedChapters },
            )
            assertEquals(
                expected = 1,
                actual = database.verseDao().countVersesByChapterAndVersion(
                    chapterId = SECOND_CHAPTER_ID,
                    versionId = VERSION_ID,
                ),
            )
        }

    @Test
    fun `GIVEN an update cut off WHEN deleting the version THEN forgets its text and its outdated chapters`() =
        runTest {
            // Given
            val verseIds = seedDownloadedVersion()
            database.verseDao().markChaptersOutdated(VERSION_ID)

            // When
            database.verseDao().deleteVerseTextsByVersion(VERSION_ID)

            // Then
            assertEquals(
                expected = emptyList(),
                actual = loadStoredTexts(),
            )
            // A text stored afterwards counts right away only if the mark is gone.
            database.verseDao().upsertVerseTexts(
                listOf(
                    verseText(
                        verseId = verseIds.first(),
                        text = "Downloaded again",
                    ),
                ),
            )
            assertEquals(
                expected = 1,
                actual = database.verseDao().countChaptersWithVersesByVersion(VERSION_ID),
            )
        }

    private suspend fun seedDownloadedVersion(): List<Long> {
        val verseIds = seedGenesisChapterOne()
        database.bibleVersionDao().insertVersion(
            BibleVersionEntity(
                id = VERSION_ID,
                status = DownloadStatus.DONE,
                totalChapters = 1189,
                contentVersion = "1.0.0",
            ),
        )
        database.verseDao().upsertVerseTexts(
            verseIds.zip(listOf("Old one", "Old two")).map { (verseId, text) ->
                verseText(
                    verseId = verseId,
                    text = text,
                )
            },
        )
        return verseIds
    }

    private suspend fun loadStoredTexts(): List<String> = database
        .verseDao()
        .getVersesWithTextsByChapterId(CHAPTER_ID)
        .flatMap { verse -> verse.texts.map { it.text } }

    private fun verseText(
        verseId: Long,
        text: String,
    ): VerseTextEntity = VerseTextEntity(
        verseId = verseId,
        bibleVersionId = VERSION_ID,
        text = text,
        id = 0,
        heading = null,
    )

    @Test
    fun `GIVEN a verse range read WHEN listing the pending reads THEN addresses each verse by its chapter`() = runTest {
        // Given
        seedGenesisChapterOne()

        // When
        database.verseDao().updateVerseReadStatusRange(
            chapterId = CHAPTER_ID,
            startVerse = 1,
            endVerse = 2,
            isRead = true,
            updatedAt = 10L,
        )

        // Then
        assertEquals(
            expected = listOf(1, 2).map { verseNumber ->
                PendingVerseRead(
                    bookId = BOOK_ID,
                    chapterNumber = 1,
                    verseNumber = verseNumber,
                    isRead = true,
                    readUpdatedAt = 10L,
                )
            },
            actual = database.verseDao().getPendingReadSyncVerses(),
        )
    }

    private suspend fun seedGenesisChapterOne(): List<Long> {
        database.bookDao().insertBook(
            BookEntity(
                id = BOOK_ID,
                favoriteUpdatedAt = null,
                isFavoritePendingSync = false,
                isRead = false,
                isFavorite = false,
            ),
        )
        database.chapterDao().insertChapter(
            ChapterEntity(
                id = CHAPTER_ID,
                number = 1,
                bookId = BOOK_ID,
                isRead = false,
                readUpdatedAt = null,
                isReadPendingSync = false,
            ),
        )
        return database.verseDao().upsertVerses(
            listOf(1, 2).map { number ->
                VerseEntity(
                    id = 0,
                    number = number,
                    chapterId = CHAPTER_ID,
                    isRead = false,
                    readUpdatedAt = null,
                    isReadPendingSync = false,
                )
            },
        )
    }

    private companion object {
        const val BOOK_ID = "GEN"
        const val CHAPTER_ID = 1L
        const val SECOND_CHAPTER_ID = 2L
        const val VERSION_ID = "ACF"
        const val OTHER_VERSION_ID = "KJV"
    }
}
