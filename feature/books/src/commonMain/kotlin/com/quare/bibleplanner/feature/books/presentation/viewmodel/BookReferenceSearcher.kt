package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.model.SelectedBibleTextSourceModel
import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassages
import com.quare.bibleplanner.core.books.domain.usecase.GetChapterVerseTexts
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageVerseText
import com.quare.bibleplanner.feature.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.feature.books.presentation.model.BookReferenceResultModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

// Why: keeps the verse texts already read in the version in use, so typing on doesn't read the same chapter again.
internal class BookReferenceSearcher(
    private val findScripturePassages: FindScripturePassages,
    private val getChapterVerseTexts: GetChapterVerseTexts,
) {
    private var textSource: SelectedBibleTextSourceModel? = null
    private var verseTexts: Map<ChapterLocationModel, Map<Int, String>> = emptyMap()
    private var requestedChapters: Set<ChapterLocationModel> = emptySet()
    private var chaptersWithoutText: Set<ChapterLocationModel> = emptySet()
    private var failedChapters: Set<ChapterLocationModel> = emptySet()

    /*
     * Why: another version, or the same one downloaded or deleted, makes every text read so far stale (missing ones
     * may exist now, shown ones may be gone), so they are all read again.
     */
    fun setTextSource(textSource: SelectedBibleTextSourceModel) {
        if (this.textSource == textSource) return
        this.textSource = textSource
        verseTexts = emptyMap()
        requestedChapters = emptySet()
        chaptersWithoutText = emptySet()
        failedChapters = emptySet()
    }

    fun search(
        query: String,
        books: List<BookDataModel>,
        bookNames: Map<BookId, String>,
    ): BookReferenceResultModel? {
        val result = findScripturePassages(
            query = query,
            books = books,
            bookNames = bookNames,
        ) ?: return null
        val chapterCounts = books.associate { book -> book.id to book.chapters.size }

        fun nameOf(bookId: BookId): String = bookNames[bookId] ?: bookId.name
        return when (result) {
            is ScriptureReferenceSearch.Passages -> BookReferenceResultModel(
                passages = result.passages.map { passage ->
                    passage.toModel(
                        bookName = nameOf(passage.bookId),
                        chapterCount = chapterCounts[passage.bookId] ?: 0,
                    )
                },
                notice = null,
                bookIds = result.passages.map { it.bookId }.toSet(),
            )

            is ScriptureReferenceSearch.ChapterNotFound -> BookReferenceResultModel(
                passages = emptyList(),
                notice = BookReferenceNoticeModel.ChapterNotFound(
                    bookName = nameOf(result.bookId),
                    chapterNumber = result.chapterNumber,
                    chapterCount = result.chapterCount,
                ),
                bookIds = setOf(result.bookId),
            )

            is ScriptureReferenceSearch.VerseNotFound -> BookReferenceResultModel(
                passages = emptyList(),
                notice = BookReferenceNoticeModel.VerseNotFound(
                    bookName = nameOf(result.bookId),
                    chapterNumber = result.chapterNumber,
                    verseNumber = result.verseNumber,
                    verseCount = result.verseCount,
                ),
                bookIds = setOf(result.bookId),
            )
        }
    }

    // Why: the chapters whose verse texts a shown passage still waits for, each asked for only once per version.
    fun findChaptersToLoad(result: BookReferenceResultModel?): Set<ChapterLocationModel> {
        if (textSource == null || result == null) return emptySet()
        return result.passages
            .filter { it.startVerse != null }
            .map { passage ->
                ChapterLocationModel(
                    bookId = passage.bookId,
                    chapterNumber = passage.chapterNumber,
                )
            }.filterNot { it in requestedChapters }
            .toSet()
            .also { requestedChapters = requestedChapters + it }
    }

    suspend fun loadVerseTexts(chapters: Set<ChapterLocationModel>) {
        val loadingSource = textSource ?: return
        val results = coroutineScope {
            chapters
                .map { chapter ->
                    async {
                        chapter to readVerseTexts(
                            versionId = loadingSource.versionId,
                            chapter = chapter,
                        )
                    }
                }.awaitAll()
        }
        // Why: texts read before the version changed, finished downloading or was deleted no longer match it.
        if (textSource != loadingSource) return
        results.forEach { (chapter, result) ->
            val texts = result.getOrNull()
            when {
                texts == null -> failedChapters = failedChapters + chapter
                texts.isEmpty() -> chaptersWithoutText = chaptersWithoutText + chapter
                else -> verseTexts = verseTexts + (chapter to texts)
            }
        }
    }

    // Why: a failed read leaves the row without text instead of ending the screen.
    private suspend fun readVerseTexts(
        versionId: String,
        chapter: ChapterLocationModel,
    ): Result<Map<Int, String>> = suspendRunCatching {
        getChapterVerseTexts(
            ChapterRef(
                bibleVersionId = versionId,
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
            ),
        )
    }

    private fun ScripturePassage.toModel(
        bookName: String,
        chapterCount: Int,
    ): BookPassageModel = BookPassageModel(
        bookId = bookId,
        title = toTitle(bookName),
        chapterNumber = chapterNumber,
        chapterCount = chapterCount,
        startVerse = startVerse,
        endVerse = endVerse,
        isChapterRead = isChapterRead,
        verseText = toVerseText(),
    )

    private fun ScripturePassage.toTitle(bookName: String): String {
        val verses = when {
            startVerse == null -> ""
            endVerse == null -> ":$startVerse"
            else -> ":$startVerse–$endVerse"
        }
        return "$bookName $chapterNumber$verses"
    }

    private fun ScripturePassage.toVerseText(): BookPassageVerseText? {
        val start = startVerse ?: return null
        val chapter = ChapterLocationModel(
            bookId = bookId,
            chapterNumber = chapterNumber,
        )
        if (chapter in failedChapters) return BookPassageVerseText.Hidden
        if (chapter in chaptersWithoutText) return BookPassageVerseText.Unavailable
        val chapterTexts = verseTexts[chapter] ?: return BookPassageVerseText.Loading
        val text = (start..(endVerse ?: start))
            .mapNotNull(chapterTexts::get)
            .joinToString(separator = " ")
        // Why: the chapter is downloaded, so a verse without text is one this translation omits, not a missing download.
        return if (text.isBlank()) BookPassageVerseText.Hidden else BookPassageVerseText.Loaded(text)
    }
}
