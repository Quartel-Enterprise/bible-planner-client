package com.quare.bibleplanner.feature.read.presentation.factory

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.books.domain.usecase.GetChapterIdUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesWithTextsByChapterIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleDownloadProblem
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionsFailure
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterAnnotations
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReadingBibleModel
import com.quare.bibleplanner.feature.read.domain.usecase.GetReadNavigationSuggestionsModelUseCase
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveReadingBible
import com.quare.bibleplanner.feature.read.presentation.mapper.ChapterVersesUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.model.ChapterLoadResult
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadDataUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadHeaderUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import software.quare.loadable.Loadable
import software.quare.loadable.loadedOrNull
import software.quare.loadable.toLoaded
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadDataPresentationModelFactory(
    private val getSelectedVersionIdFlow: GetSelectedVersionIdFlowUseCase,
    private val getChapterId: GetChapterIdUseCase,
    private val getVersesWithTextsByChapterIdFlow: GetVersesWithTextsByChapterIdFlowUseCase,
    private val getReadNavigationSuggestionsModelFlow: GetReadNavigationSuggestionsModelUseCase,
    private val observeChapterAnnotations: ObserveChapterAnnotations,
    private val observeReadingBible: ObserveReadingBible,
    private val observeBibleDownloadProblem: ObserveBibleDownloadProblem,
    private val observeConnectionTrouble: ObserveConnectionTrouble,
    private val observeBibleVersionsFailure: ObserveBibleVersionsFailure,
    private val chapterVersesUiModelMapper: ChapterVersesUiModelMapper,
) : ObserveReadData {
    private val downloadStallTimeout: Duration = 8.seconds

    // Why: before its first chapter a download prepares the books and asks for several at once, which shows no progress.
    private val downloadStartStallTimeout: Duration = 20.seconds

    override fun invoke(
        bookId: BookId,
        chapterNumber: Int,
        isInitiallyRead: Boolean,
        isFromBookDetails: Boolean,
        prependedChapters: List<ReadNavigationSuggestionModel>,
        appendedChapters: List<ReadNavigationSuggestionModel>,
    ): Flow<ReadDataUiModel> = flow {
        getReadNavigationSuggestionsModelFlow(
            shouldForceCanonOrder = isFromBookDetails,
            currentBookId = bookId,
            currentChapterNumber = chapterNumber,
        ).collect { navigationSuggestions ->
            val chapterFlows = prependedChapters.map(::observeChapter) +
                observeChapter(
                    bookId = bookId,
                    chapterNumber = chapterNumber,
                ) +
                appendedChapters.map(::observeChapter)
            emitAll(
                combine(
                    combine(chapterFlows) { results -> results.toList() },
                    getSelectedVersionIdFlow(),
                    observeReadingDownload(),
                    observeProblem(),
                ) { chapterResults, versionId, readingDownload, problem ->
                    val chapterResult = chapterResults[prependedChapters.size]
                    val chapter = (chapterResult as? ChapterLoadResult.Loaded)?.chapter
                    ReadDataUiModel(
                        header = ReadHeaderUiModel(
                            bookId = bookId,
                            chapterNumber = chapterNumber,
                            isChapterRead = chapter?.isRead ?: isInitiallyRead,
                            navigationSuggestions = navigationSuggestions,
                            versionAbbreviation = versionId.uppercase().toLoaded(),
                        ),
                        content = toContent(
                            chapterResult = chapterResult,
                            precedingChapters = chapterResults
                                .take(prependedChapters.size)
                                .mapNotNull { (it as? ChapterLoadResult.Loaded)?.chapter },
                            followingChapters = chapterResults
                                .drop(prependedChapters.size + 1)
                                .mapNotNull { (it as? ChapterLoadResult.Loaded)?.chapter },
                            readingDownload = readingDownload,
                            problem = problem,
                        ),
                    )
                },
            )
        }
    }

    private fun observeReadingDownload(): Flow<Loadable<ReadingDownload>> = observeReadingBible()
        .distinctUntilChanged()
        .transformLatest { reading ->
            emit(
                ReadingDownload(
                    reading = reading,
                    isStalled = false,
                ).toLoaded(),
            )
            val status = reading.bible?.downloadStatus
            if (status is DownloadStatusModel.InProgress.Downloading) {
                delay(if (status.progress > 0f) downloadStallTimeout else downloadStartStallTimeout)
                emit(
                    ReadingDownload(
                        reading = reading,
                        isStalled = true,
                    ).toLoaded(),
                )
            }
        }.onStart<Loadable<ReadingDownload>> { emit(Loadable.Loading) }

    private fun observeProblem(): Flow<ReadingProblem> = combine(
        getSelectedVersionIdFlow().flatMapLatest(observeBibleDownloadProblem::invoke),
        observeConnectionTrouble().onStart { emit(null) },
        observeBibleVersionsFailure().onStart { emit(null) },
    ) { ofDownload, trouble, versionsFailure ->
        ReadingProblem(
            ofDownload = ofDownload,
            ofConnection = trouble?.cause?.let(BibleDownloadProblemModel::Connection),
            ofVersions = versionsFailure?.let(BibleDownloadProblemModel::Connection),
        )
    }.distinctUntilChanged()

    private fun toContent(
        chapterResult: ChapterLoadResult,
        precedingChapters: List<ReadChapterUiModel>,
        followingChapters: List<ReadChapterUiModel>,
        readingDownload: Loadable<ReadingDownload>,
        problem: ReadingProblem,
    ): ReadContentUiState = when (chapterResult) {
        ChapterLoadResult.ChapterMissing -> ReadContentUiState.Error.Unknown(
            errorUiEvent = ReadUiEvent.OnRetryClick,
        )

        ChapterLoadResult.TextMissing -> readingDownload.loadedOrNull()?.let { loaded ->
            val (reading, isDownloadStalled) = loaded.value
            val (bible, isFirstReadingDownload, readableVersionId) = reading
            val isMoving = !isDownloadStalled && bible?.downloadStatus is DownloadStatusModel.InProgress.Downloading
            ReadContentUiState.Error.ChapterNotFound(
                errorUiEvent = ReadUiEvent.ManageBibleVersions,
                selectedBibleVersionName = bible?.version?.name.orEmpty(),
                downloadStatus = if (isFirstReadingDownload) {
                    // Why: it is about to start by itself, so the screen never offers it as if it had to be asked for.
                    DownloadStatusModel.InProgress.Downloading(progress = 0f)
                } else {
                    bible?.downloadStatus ?: DownloadStatusModel.NotStarted
                },
                versionSizeInBytes = bible?.version?.size,
                isDownloadStalled = isDownloadStalled,
                // Why: a download that moves proves the connection works, whatever other requests say.
                problem = problem.ofDownload
                    ?: problem.ofConnection.takeUnless { isMoving }
                    // Why: without the list of versions there is nothing to download, nor a version to name.
                    ?: problem.ofVersions.takeIf { bible == null },
                readableVersionId = readableVersionId,
                isResumedWhenFixed = problem.ofDownload != null || bible == null,
            )
        } ?: ReadContentUiState.Loading

        is ChapterLoadResult.Loaded -> ReadContentUiState.Success(
            chapters = precedingChapters + chapterResult.chapter + followingChapters,
        )
    }

    private fun observeChapter(chapter: ReadNavigationSuggestionModel): Flow<ChapterLoadResult> = observeChapter(
        bookId = chapter.bookId,
        chapterNumber = chapter.chapterNumber,
    )

    private fun observeChapter(
        bookId: BookId,
        chapterNumber: Int,
    ): Flow<ChapterLoadResult> = flow {
        val chapterId = getChapterId(
            bookId = bookId,
            chapterNumber = chapterNumber,
        )
        if (chapterId == null) {
            emit(ChapterLoadResult.ChapterMissing)
            return@flow
        }
        emitAll(
            /*
             * Why: the version leads because annotations are scoped to it; switching version must
             * resubscribe them instead of showing the previous version's annotations.
             */
            getSelectedVersionIdFlow().flatMapLatest { versionId ->
                combine(
                    /*
                     * Why: Room re-runs the query on any verse-table write, so a version download re-emits
                     * identical rows thousands of times; dropping them avoids rebuilding every verse on main.
                     */
                    getVersesWithTextsByChapterIdFlow(chapterId).distinctUntilChanged(),
                    observeChapterAnnotations(
                        ChapterRef(
                            bibleVersionId = versionId,
                            bookId = bookId,
                            chapterNumber = chapterNumber,
                        ),
                    ),
                ) { versesWithTexts, annotations ->
                    val verses = chapterVersesUiModelMapper.map(
                        versesWithTexts = versesWithTexts,
                        versionId = versionId,
                        annotations = annotations,
                    )
                    if (verses.isEmpty()) return@combine ChapterLoadResult.TextMissing
                    ChapterLoadResult.Loaded(
                        ReadChapterUiModel(
                            chapter = ChapterRef(
                                bibleVersionId = versionId,
                                bookId = bookId,
                                chapterNumber = chapterNumber,
                            ),
                            isRead = versesWithTexts.all { it.verse.isRead },
                            verses = verses,
                        ),
                    )
                }
            },
        )
    }

    private data class ReadingProblem(
        val ofDownload: BibleDownloadProblemModel?,
        val ofConnection: BibleDownloadProblemModel?,
        val ofVersions: BibleDownloadProblemModel?,
    )

    private data class ReadingDownload(
        val reading: ReadingBibleModel,
        val isStalled: Boolean,
    )
}
