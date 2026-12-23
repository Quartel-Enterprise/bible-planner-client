package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.GetChapterIdUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesWithTextsByChapterIdFlowUseCase
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Observes Genesis 1, of three verses, in the version ACF. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveChapterVersesUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var emissions: List<List<WatchVerseModel>>

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN a chapter stored in two versions WHEN observing it THEN has its verses in the asked version`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            storeTexts(
                versionId = OTHER_VERSION_ID,
                verseNumbers = 1..3,
            )
            storeTexts(
                versionId = VERSION_ID,
                verseNumbers = 1..3,
            )

            // When
            runCurrent()

            // Then
            assertEquals(versesOf(1..3), emissions.last())
        }

    @Test
    fun `GIVEN a chapter stored only in another version WHEN observing it THEN is empty`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        storeTexts(
            versionId = OTHER_VERSION_ID,
            verseNumbers = 1..3,
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf(emptyList()), emissions)
    }

    @Test
    fun `GIVEN a chapter without its text WHEN it is downloaded THEN emits its verses`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        runCurrent()

        // When
        storeTexts(
            versionId = VERSION_ID,
            verseNumbers = 1..3,
        )
        runCurrent()

        // Then
        assertEquals(listOf(emptyList(), versesOf(1..3)), emissions)
    }

    @Test
    fun `GIVEN a version without one of the verses WHEN observing the chapter THEN leaves that verse out`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            storeTexts(
                versionId = VERSION_ID,
                verseNumbers = 1..2,
            )

            // When
            runCurrent()

            // Then
            assertEquals(versesOf(1..2), emissions.last())
        }

    @Test
    fun `GIVEN the chapter on screen WHEN it is marked as read THEN does not emit the same verses again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            storeTexts(
                versionId = VERSION_ID,
                verseNumbers = 1..3,
            )
            runCurrent()
            val emissionsBefore = emissions.size

            // When
            markChapterRead()
            runCurrent()

            // Then
            assertEquals(emissionsBefore, emissions.size)
        }

    @Test
    fun `GIVEN a Bible not stored yet WHEN observing a chapter THEN is empty`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isBookStored = false)

        // When
        runCurrent()

        // Then
        assertEquals(listOf(emptyList()), emissions)
    }

    // A first launch may open the reader while the rows of the Bible are still being inserted.
    @Test
    fun `GIVEN a Bible not stored yet WHEN its rows and the text arrive THEN emits the verses`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isBookStored = false)
            runCurrent()

            // When
            insertGenesis()
            storeTexts(
                versionId = VERSION_ID,
                verseNumbers = 1..3,
            )
            runCurrent()

            // Then
            assertEquals(versesOf(1..3), emissions.last())
        }

    private fun versesOf(verseNumbers: IntRange): List<WatchVerseModel> = verseNumbers.map { number ->
        WatchVerseModel(
            number = number,
            text = "$VERSION_ID $number",
        )
    }

    private suspend fun insertGenesis() {
        database.insertBook(
            bookId = BookId.GEN,
            versesPerChapter = listOf(3, 2),
        )
    }

    private suspend fun storeTexts(
        versionId: String,
        verseNumbers: IntRange,
    ) {
        val verseDao = database.database.verseDao()
        verseDao.upsertVerseTexts(
            verseDao
                .getVersesWithTextsByChapterId(getGenesis1Id())
                .map { verseWithTexts -> verseWithTexts.verse }
                .filter { verse -> verse.number in verseNumbers }
                .map { verse ->
                    VerseTextEntity(
                        id = 0,
                        verseId = verse.id,
                        bibleVersionId = versionId,
                        text = "$versionId ${verse.number}",
                        heading = null,
                    )
                },
        )
    }

    private suspend fun markChapterRead() {
        val verseDao = database.database.verseDao()
        verseDao.upsertVerses(
            verseDao
                .getVersesWithTextsByChapterId(getGenesis1Id())
                .map { verseWithTexts -> verseWithTexts.verse.copy(isRead = true) },
        )
    }

    private suspend fun getGenesis1Id(): Long = checkNotNull(
        GetChapterIdUseCase(database.database.chapterDao())(
            bookId = BookId.GEN,
            chapterNumber = 1,
        ),
    )

    private suspend fun TestScope.prepareScenario(isBookStored: Boolean = true) {
        database = InMemoryBibleDatabase(testDispatcher)
        listOf(VERSION_ID, OTHER_VERSION_ID).forEach { versionId ->
            database.database.bibleVersionDao().insertVersion(
                BibleVersionEntity(
                    id = versionId,
                    status = DownloadStatus.PAUSED,
                    totalChapters = 1189,
                    contentVersion = "",
                ),
            )
        }
        if (isBookStored) insertGenesis()
        val observeChapterVerses = ObserveChapterVersesUseCase(
            chapterDao = database.database.chapterDao(),
            getVersesWithTexts = GetVersesWithTextsByChapterIdFlowUseCase(database.database.verseDao()),
        )
        emissions = mutableListOf<List<WatchVerseModel>>().also { collected ->
            backgroundScope.launch {
                observeChapterVerses(
                    ChapterRef(
                        bibleVersionId = VERSION_ID,
                        bookId = BookId.GEN,
                        chapterNumber = 1,
                    ),
                ).collect(collected::add)
            }
        }
    }

    private companion object {
        const val VERSION_ID = "ACF"
        const val OTHER_VERSION_ID = "NVI"
    }
}
