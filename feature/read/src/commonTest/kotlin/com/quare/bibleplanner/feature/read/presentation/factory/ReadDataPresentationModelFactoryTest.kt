package com.quare.bibleplanner.feature.read.presentation.factory

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.model.VersionModel
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.books.domain.usecase.GetChapterIdUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesWithTextsByChapterIdFlowUseCase
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.testing.FakeDeletedVersionRepository
import com.quare.bibleplanner.core.books.testing.bibleModel
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlannedReadDateForDayUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.testing.FakePlanRepository
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity
import com.quare.bibleplanner.core.provider.room.relation.VerseWithTexts
import com.quare.bibleplanner.core.provider.room.testing.ThrowingVerseDao
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.verseannotations.domain.model.ChapterAnnotations
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionsModel
import com.quare.bibleplanner.feature.read.domain.usecase.GetReadNavigationSuggestionsModelUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.impl.ObserveReadingBibleUseCase
import com.quare.bibleplanner.feature.read.fake.ThrowingChapterDao
import com.quare.bibleplanner.feature.read.fake.passage
import com.quare.bibleplanner.feature.read.fake.singleWeek
import com.quare.bibleplanner.feature.read.presentation.mapper.ChapterVersesUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadDataUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class ReadDataPresentationModelFactoryTest {
    private val versionId = "nvi"
    private val selectedBible = BibleModel(
        version = VersionModel(
            id = versionId,
            name = "Nova Versão Internacional",
            version = "1",
            language = Language.PORTUGUESE_BRAZIL,
            chapters = 1189,
            size = 4_000_000L,
        ),
        downloadedChapters = 10,
        downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.4f),
        isSelected = true,
        isWaitingForDownload = false,
        hasPendingUpdate = false,
    )
    private val stallTimeout = 8.seconds
    private val startStallTimeout = 20.seconds
    private val downloadProblem = MutableStateFlow<BibleDownloadProblemModel?>(null)
    private val versionsFailure = MutableStateFlow<ConnectionFailureCause?>(null)
    private val connectionTrouble = MutableStateFlow<ConnectionTrouble?>(null)
    private lateinit var factory: ReadDataPresentationModelFactory

    @Test
    fun `GIVEN a downloaded chapter WHEN observing it THEN shows its verses under a header with its neighbours`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val data = observe(chapterNumber = 2).first()

            // Then
            assertEquals(
                expected = BookId.GEN,
                actual = data.header.bookId,
            )
            assertEquals(
                expected = Loadable.Loaded("NVI"),
                actual = data.header.versionAbbreviation,
            )
            assertTrue(data.header.isChapterRead)
            assertEquals(
                expected = ReadNavigationSuggestionsModel(
                    previous = ReadNavigationSuggestionModel(
                        bookId = BookId.GEN,
                        chapterNumber = 1,
                    ),
                    next = ReadNavigationSuggestionModel(
                        bookId = BookId.GEN,
                        chapterNumber = 3,
                    ),
                ),
                actual = data.header.navigationSuggestions,
            )
            val chapter = assertIs<ReadContentUiState.Success>(data.content).chapters.single()
            assertEquals(
                expected = listOf(
                    VerseUiModel(
                        number = 1,
                        heading = null,
                        text = "GEN 2:1",
                        isSelected = false,
                        highlightColor = null,
                        isSaved = true,
                        noteMark = null,
                        highlightRanges = emptyList(),
                        selectedPhrase = null,
                    ),
                    VerseUiModel(
                        number = 2,
                        heading = null,
                        text = "GEN 2:2",
                        isSelected = false,
                        highlightColor = null,
                        isSaved = false,
                        noteMark = null,
                        highlightRanges = emptyList(),
                        selectedPhrase = null,
                    ),
                ),
                actual = chapter.verses,
            )
        }

    @Test
    fun `GIVEN a chapter with an unread verse WHEN observing it THEN the header shows it unread`() = runTest {
        // Given
        prepareScenario()

        // When
        val data = observe(chapterNumber = 1).first()

        // Then
        assertFalse(data.header.isChapterRead)
    }

    @Test
    fun `GIVEN a chapter missing from the index WHEN observing it THEN offers a retry keeping the read state`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val data = observe(
                chapterNumber = 50,
                isInitiallyRead = true,
            ).first()

            // Then
            assertEquals(
                expected = ReadContentUiState.Error.Unknown(errorUiEvent = ReadUiEvent.OnRetryClick),
                actual = data.content,
            )
            assertTrue(data.header.isChapterRead)
        }

    @Test
    fun `GIVEN a version without the chapter text WHEN observing it THEN asks to finish downloading it`() = runTest {
        // Given
        prepareScenario()

        // When
        val data = observe(chapterNumber = 3).first { it.content != ReadContentUiState.Loading }

        // Then
        assertEquals(
            expected = ReadContentUiState.Error.ChapterNotFound(
                errorUiEvent = ReadUiEvent.ManageBibleVersions,
                selectedBibleVersionName = "Nova Versão Internacional",
                downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.4f),
                versionSizeInBytes = 4_000_000L,
                isDownloadStalled = false,
                problem = null,
                readableVersionId = null,
                isResumedWhenFixed = false,
            ),
            actual = data.content,
        )
    }

    @Test
    fun `GIVEN a download that failed WHEN observing the missing chapter THEN tells why`() = runTest {
        // Given
        prepareScenario()
        downloadProblem.value = BibleDownloadProblemModel.NoStorage

        // When
        val content = observe(chapterNumber = 3).first { it.content != ReadContentUiState.Loading }.content

        // Then
        assertEquals(
            BibleDownloadProblemModel.NoStorage,
            assertIs<ReadContentUiState.Error.ChapterNotFound>(content).problem,
        )
    }

    @Test
    fun `GIVEN an outage WHEN observing the missing chapter THEN tells its cause`() = runTest {
        // Given
        prepareScenario()
        connectionTrouble.value = ConnectionTrouble(
            cause = ConnectionFailureCause.SERVER,
            lastAttemptAtMillis = null,
        )

        // When
        val content = observe(chapterNumber = 3)
            .map { it.content }
            .filterIsInstance<ReadContentUiState.Error.ChapterNotFound>()
            .first { it.problem != null }

        // Then
        assertEquals(BibleDownloadProblemModel.Connection(ConnectionFailureCause.SERVER), content.problem)
    }

    @Test
    fun `GIVEN a first run whose list of versions failed WHEN observing THEN tells why instead of a download`() =
        runTest {
            // Given
            prepareScenario(
                bibleRepository = FakeBibleRepository(
                    bibles = emptyList(),
                    selectedVersionId = versionId,
                ),
            )
            versionsFailure.value = ConnectionFailureCause.SERVER

            // When
            val content = observe(chapterNumber = 3)
                .map { it.content }
                .filterIsInstance<ReadContentUiState.Error.ChapterNotFound>()
                .first { it.problem != null }

            // Then
            assertEquals(BibleDownloadProblemModel.Connection(ConnectionFailureCause.SERVER), content.problem)
            assertTrue(content.isResumedWhenFixed)
        }

    @Test
    fun `GIVEN no selected version and no text WHEN observing THEN asks to download without a version name`() =
        runTest {
            // Given
            prepareScenario(
                bibleRepository = FakeBibleRepository(
                    bibles = emptyList(),
                    selectedVersionId = versionId,
                ),
            )

            // When
            val data = observe(chapterNumber = 3).first { it.content != ReadContentUiState.Loading }

            // Then
            assertEquals(
                expected = ReadContentUiState.Error.ChapterNotFound(
                    errorUiEvent = ReadUiEvent.ManageBibleVersions,
                    selectedBibleVersionName = "",
                    downloadStatus = DownloadStatusModel.NotStarted,
                    versionSizeInBytes = null,
                    isDownloadStalled = false,
                    problem = null,
                    readableVersionId = null,
                    isResumedWhenFixed = true,
                ),
                actual = data.content,
            )
        }

    @Test
    fun `GIVEN the versions still loading and no text WHEN observing THEN keeps the chapter loading`() = runTest {
        // Given
        prepareScenario(
            bibleRepository = object : BibleRepository by FakeBibleRepository(
                bibles = emptyList(),
                selectedVersionId = versionId,
            ) {
                override fun getBiblesFlow(): Flow<List<BibleModel>> = MutableSharedFlow()
            },
        )

        // When
        val data = observe(chapterNumber = 3).first()

        // Then
        assertEquals(
            expected = ReadContentUiState.Loading,
            actual = data.content,
        )
    }

    @Test
    fun `GIVEN chapters pulled in around the current one WHEN observing THEN lays them out in reading order`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val data = observe(
                chapterNumber = 2,
                prependedChapters = listOf(
                    ReadNavigationSuggestionModel(
                        bookId = BookId.GEN,
                        chapterNumber = 1,
                    ),
                ),
                appendedChapters = listOf(
                    ReadNavigationSuggestionModel(
                        bookId = BookId.GEN,
                        chapterNumber = 50,
                    ),
                ),
            ).first()

            // Then
            val chapters = assertIs<ReadContentUiState.Success>(data.content).chapters
            assertEquals(
                expected = listOf(1, 2),
                actual = chapters.map { it.chapter.chapterNumber },
            )
            assertEquals(
                expected = listOf(false, true),
                actual = chapters.map(ReadChapterUiModel::isRead),
            )
        }

    @Test
    fun `GIVEN a first reading WHEN observing a missing chapter THEN shows its version as downloading`() = runTest {
        // Given
        prepareScenario(
            bibleRepository = repositoryWith(DownloadStatusModel.NotStarted),
            isFirstReadingDownloadAutomatic = true,
        )

        // When
        val data = observe(chapterNumber = 3).first { it.content != ReadContentUiState.Loading }

        // Then
        assertEquals(
            expected = DownloadStatusModel.InProgress.Downloading(progress = 0f),
            actual = assertIs<ReadContentUiState.Error.ChapterNotFound>(data.content).downloadStatus,
        )
    }

    @Test
    fun `GIVEN a first reading without a list of versions WHEN it loads THEN never offers the version to download`() =
        runTest {
            // Given
            val bibleRepository = FakeBibleRepository(
                bibles = emptyList(),
                selectedVersionId = versionId,
            )
            prepareScenario(
                bibleRepository = bibleRepository,
                isFirstReadingDownloadAutomatic = true,
            )
            val states = collectMissingChapter()
            states.clear()

            // When
            bibleRepository.bibles.value = listOf(bibleWith(DownloadStatusModel.NotStarted))
            runCurrent()

            // Then
            assertEquals(
                expected = setOf<DownloadStatusModel>(DownloadStatusModel.InProgress.Downloading(progress = 0f)),
                actual = states.map { state -> state.downloadStatus }.toSet(),
            )
        }

    @Test
    fun `GIVEN a first reading WHEN its download starts THEN never offers the version to download`() = runTest {
        // Given
        val bibleRepository = repositoryWith(DownloadStatusModel.NotStarted)
        prepareScenario(
            bibleRepository = bibleRepository,
            isFirstReadingDownloadAutomatic = true,
        )
        val states = collectMissingChapter()

        // When
        bibleRepository.bibles.value = listOf(bibleWith(DownloadStatusModel.InProgress.Downloading(progress = 0f)))
        runCurrent()

        // Then
        assertEquals(
            expected = setOf<DownloadStatusModel>(DownloadStatusModel.InProgress.Downloading(progress = 0f)),
            actual = states.map { state -> state.downloadStatus }.toSet(),
        )
    }

    @Test
    fun `GIVEN a download WHEN 8 seconds pass without progress THEN it is stalled`() = runTest {
        // Given
        prepareScenario(bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Downloading(progress = 0.1f)))
        val states = collectMissingChapter()

        // When
        advanceTimeBy(stallTimeout)
        runCurrent()

        // Then
        assertTrue(states.last().isDownloadStalled)
    }

    @Test
    fun `GIVEN a download WHEN less than 8 seconds pass without progress THEN it is not stalled`() = runTest {
        // Given
        prepareScenario(bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Downloading(progress = 0.1f)))
        val states = collectMissingChapter()

        // When
        advanceTimeBy(stallTimeout - 1.milliseconds)
        runCurrent()

        // Then
        assertFalse(states.any { state -> state.isDownloadStalled })
    }

    @Test
    fun `GIVEN a download without its first chapter WHEN 20 seconds pass THEN it is stalled`() = runTest {
        // Given
        prepareScenario(bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Downloading(progress = 0f)))
        val states = collectMissingChapter()

        // When
        advanceTimeBy(startStallTimeout)
        runCurrent()

        // Then
        assertTrue(states.last().isDownloadStalled)
    }

    @Test
    fun `GIVEN a download without its first chapter WHEN less than 20 seconds pass THEN it is not stalled`() = runTest {
        // Given
        prepareScenario(bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Downloading(progress = 0f)))
        val states = collectMissingChapter()

        // When
        advanceTimeBy(startStallTimeout - 1.milliseconds)
        runCurrent()

        // Then
        assertFalse(states.any { state -> state.isDownloadStalled })
    }

    @Test
    fun `GIVEN a slow download WHEN it moves every 7 seconds THEN it is never stalled`() = runTest {
        // Given
        val bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Downloading(progress = 0f))
        prepareScenario(bibleRepository = bibleRepository)
        val states = collectMissingChapter()

        // When
        listOf(0.1f, 0.2f, 0.3f).forEach { progress ->
            advanceTimeBy(7.seconds)
            bibleRepository.bibles.value = listOf(bibleWith(DownloadStatusModel.InProgress.Downloading(progress)))
            runCurrent()
        }

        // Then
        assertFalse(states.any { state -> state.isDownloadStalled })
    }

    @Test
    fun `GIVEN a stalled download WHEN it moves THEN it is no longer stalled`() = runTest {
        // Given
        val bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Downloading(progress = 0.1f))
        prepareScenario(bibleRepository = bibleRepository)
        val states = collectMissingChapter()
        advanceTimeBy(stallTimeout)
        runCurrent()

        // When
        bibleRepository.bibles.value = listOf(bibleWith(DownloadStatusModel.InProgress.Downloading(progress = 0.2f)))
        runCurrent()

        // Then
        assertFalse(states.last().isDownloadStalled)
    }

    @Test
    fun `GIVEN a stalled download WHEN it pauses THEN it is no longer stalled`() = runTest {
        // Given
        val bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Downloading(progress = 0.1f))
        prepareScenario(bibleRepository = bibleRepository)
        val states = collectMissingChapter()
        advanceTimeBy(stallTimeout)
        runCurrent()

        // When
        bibleRepository.bibles.value = listOf(bibleWith(DownloadStatusModel.InProgress.Paused(progress = 0.1f)))
        runCurrent()

        // Then
        assertFalse(states.last().isDownloadStalled)
    }

    @Test
    fun `GIVEN a stalled download WHEN it ends THEN it is no longer stalled`() = runTest {
        // Given
        val bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Downloading(progress = 0.1f))
        prepareScenario(bibleRepository = bibleRepository)
        val states = collectMissingChapter()
        advanceTimeBy(stallTimeout)
        runCurrent()

        // When
        bibleRepository.bibles.value = listOf(bibleWith(DownloadStatusModel.Downloaded))
        runCurrent()

        // Then
        assertFalse(states.last().isDownloadStalled)
    }

    @Test
    fun `GIVEN a stalled download WHEN another version starts downloading THEN the new one is not stalled`() = runTest {
        // Given
        val stalled = bibleWith(DownloadStatusModel.InProgress.Downloading(progress = 0.1f))
        val bibleRepository = FakeBibleRepository(
            bibles = listOf(stalled),
            selectedVersionId = versionId,
        )
        prepareScenario(bibleRepository = bibleRepository)
        val states = collectMissingChapter()
        advanceTimeBy(stallTimeout)
        runCurrent()

        // When
        bibleRepository.bibles.value = listOf(
            stalled.copy(isSelected = false),
            bibleModel(
                id = "acf",
                isSelected = true,
                downloadStatus = DownloadStatusModel.InProgress.Downloading(progress = 0f),
            ),
        )
        bibleRepository.selectedVersionId.value = "acf"
        runCurrent()

        // Then
        assertFalse(states.last().isDownloadStalled)
    }

    @Test
    fun `GIVEN a version not started WHEN time passes THEN it is never stalled`() = runTest {
        // Given
        prepareScenario(bibleRepository = repositoryWith(DownloadStatusModel.NotStarted))
        val states = collectMissingChapter()

        // When
        advanceTimeBy(stallTimeout * 2)
        runCurrent()

        // Then
        assertFalse(states.any { state -> state.isDownloadStalled })
    }

    @Test
    fun `GIVEN a paused download WHEN time passes THEN it is never stalled`() = runTest {
        // Given
        prepareScenario(bibleRepository = repositoryWith(DownloadStatusModel.InProgress.Paused(progress = 0.1f)))
        val states = collectMissingChapter()

        // When
        advanceTimeBy(stallTimeout * 2)
        runCurrent()

        // Then
        assertFalse(states.any { state -> state.isDownloadStalled })
    }

    private fun bibleWith(status: DownloadStatusModel): BibleModel = selectedBible.copy(downloadStatus = status)

    private fun repositoryWith(status: DownloadStatusModel): FakeBibleRepository = FakeBibleRepository(
        bibles = listOf(bibleWith(status)),
        selectedVersionId = versionId,
    )

    private fun TestScope.collectMissingChapter(): MutableList<ReadContentUiState.Error.ChapterNotFound> {
        val states = mutableListOf<ReadContentUiState.Error.ChapterNotFound>()
        backgroundScope.launch {
            observe(chapterNumber = 3).collect { data ->
                (data.content as? ReadContentUiState.Error.ChapterNotFound)?.let(states::add)
            }
        }
        runCurrent()
        return states
    }

    private fun observe(
        chapterNumber: Int,
        isInitiallyRead: Boolean = false,
        prependedChapters: List<ReadNavigationSuggestionModel> = emptyList(),
        appendedChapters: List<ReadNavigationSuggestionModel> = emptyList(),
    ): Flow<ReadDataUiModel> = factory(
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
        isInitiallyRead = isInitiallyRead,
        isFromBookDetails = false,
        prependedChapters = prependedChapters,
        appendedChapters = appendedChapters,
    )

    private fun verse(
        chapterId: Long,
        number: Int,
        isRead: Boolean,
        text: String?,
    ): VerseWithTexts {
        val verseId = chapterId * 100 + number
        return VerseWithTexts(
            verse = VerseEntity(
                id = verseId,
                number = number,
                chapterId = chapterId,
                isRead = isRead,
                readUpdatedAt = null,
                isReadPendingSync = false,
            ),
            texts = listOfNotNull(
                text?.let {
                    VerseTextEntity(
                        verseId = verseId,
                        bibleVersionId = versionId,
                        text = it,
                        id = 0,
                        heading = null,
                    )
                },
            ),
        )
    }

    private fun TestScope.prepareScenario(
        bibleRepository: BibleRepository = FakeBibleRepository(
            bibles = listOf(selectedBible),
            selectedVersionId = versionId,
        ),
        isFirstReadingDownloadAutomatic: Boolean = false,
    ) {
        val chapterIds = mapOf(1 to 1L, 2 to 2L, 3 to 3L)
        val versesByChapterId = mapOf(
            1L to listOf(
                verse(
                    chapterId = 1L,
                    number = 1,
                    isRead = true,
                    text = "GEN 1:1",
                ),
                verse(
                    chapterId = 1L,
                    number = 2,
                    isRead = false,
                    text = "GEN 1:2",
                ),
            ),
            2L to listOf(
                verse(
                    chapterId = 2L,
                    number = 1,
                    isRead = true,
                    text = "GEN 2:1",
                ),
                verse(
                    chapterId = 2L,
                    number = 2,
                    isRead = true,
                    text = "GEN 2:2",
                ),
                verse(
                    chapterId = 2L,
                    number = 3,
                    isRead = true,
                    text = null,
                ),
            ),
            3L to listOf(
                verse(
                    chapterId = 3L,
                    number = 1,
                    isRead = false,
                    text = null,
                ),
            ),
        )
        val planRepository = FakePlanRepository(
            plans = mapOf(
                ReadingPlanType.CHRONOLOGICAL to singleWeek(listOf(passage(BookId.GEN, 1, 2, 3))),
                ReadingPlanType.BOOKS to singleWeek(listOf(passage(BookId.GEN, 1, 2, 3))),
            ),
            startDate = null,
            selectedReadingPlan = ReadingPlanType.CHRONOLOGICAL,
        )
        val booksRepository = FakeBooksRepository(emptyList())
        factory = ReadDataPresentationModelFactory(
            getSelectedVersionIdFlow = GetSelectedVersionIdFlowUseCase(bibleRepository),
            getChapterId = GetChapterIdUseCase(
                object : ThrowingChapterDao() {
                    override suspend fun getChapterByBookIdAndNumber(
                        bookId: String,
                        chapterNumber: Int,
                    ): ChapterEntity? = chapterIds[chapterNumber]?.let { id ->
                        ChapterEntity(
                            id = id,
                            number = chapterNumber,
                            bookId = bookId,
                            isRead = false,
                            readUpdatedAt = null,
                            isReadPendingSync = false,
                        )
                    }
                },
            ),
            getVersesWithTextsByChapterIdFlow = GetVersesWithTextsByChapterIdFlowUseCase(
                object : ThrowingVerseDao() {
                    override fun getVersesWithTextsByChapterIdFlow(chapterId: Long): Flow<List<VerseWithTexts>> =
                        flowOf(versesByChapterId.getValue(chapterId))
                },
            ),
            getReadNavigationSuggestionsModelFlow = GetReadNavigationSuggestionsModelUseCase(
                getPlansByWeek = GetPlansByWeekUseCase(
                    planRepository = planRepository,
                    booksRepository = booksRepository,
                    getPlannedReadDateForDayUseCase = GetPlannedReadDateForDayUseCase(),
                    observeToday = { flowOf(LocalDate.parse("2026-01-01")) },
                    scoringDispatcher = StandardTestDispatcher(testScheduler),
                ),
                planRepository = planRepository,
                booksRepository = booksRepository,
            ),
            observeReadingBible = ObserveReadingBibleUseCase(
                isFirstReadingDownloadAutomatic = { isFirstReadingDownloadAutomatic },
                bibleRepository = bibleRepository,
                deletedVersionRepository = FakeDeletedVersionRepository(hasDeletedVersion = false),
            ),
            observeBibleDownloadProblem = { downloadProblem },
            observeConnectionTrouble = { connectionTrouble },
            observeBibleVersionsFailure = { versionsFailure },
            observeChapterAnnotations = {
                flowOf(
                    ChapterAnnotations(
                        highlightColorByVerse = emptyMap(),
                        highlightRangesByVerse = emptyMap(),
                        savedVerseNumbers = setOf(1),
                        noteIdByVerse = emptyMap(),
                        noteVerseNumbersById = emptyMap(),
                        handwrittenNoteIds = emptySet(),
                    ),
                )
            },
            chapterVersesUiModelMapper = ChapterVersesUiModelMapper(),
        )
    }
}
