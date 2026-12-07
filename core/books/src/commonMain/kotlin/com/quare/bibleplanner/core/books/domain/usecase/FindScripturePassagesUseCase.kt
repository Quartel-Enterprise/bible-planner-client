package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.reference.ParsedScriptureReference
import com.quare.bibleplanner.core.books.domain.reference.ScriptureBookAliases
import com.quare.bibleplanner.core.books.domain.reference.ScriptureReferenceNormalizer
import com.quare.bibleplanner.core.books.domain.reference.ScriptureReferenceParser
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId

class FindScripturePassagesUseCase : FindScripturePassages {
    private val numberedBookOrdinals: List<String> = listOf("1", "2", "3")

    // Why: the search runs on every keystroke with the same names, so their keys are built once per names map.
    private var nameKeysCache: Pair<Map<BookId, String>, Map<BookId, String>>? = null

    override fun invoke(
        query: String,
        books: List<BookDataModel>,
        bookNames: Map<BookId, String>,
    ): ScriptureReferenceSearch? {
        val reference = ScriptureReferenceParser.parse(query) ?: return null
        val nameKeys = getNameKeys(bookNames)
        val idsByName = findBookIdsByName(
            reference = reference,
            nameKeys = nameKeys,
        )
        val matchedBookIds = findBookIdsByAlias(reference) + idsByName
        val matchedBooks = books
            .filter { it.id in matchedBookIds }
            .sortedBy { it.id.ordinal }
        if (matchedBooks.isEmpty()) return null
        val passages = matchedBooks.mapNotNull { book -> book.toPassage(reference) }
        if (passages.isNotEmpty()) return ScriptureReferenceSearch.Passages(passages)
        return findLikeliestBook(
            matchedBooks = matchedBooks,
            reference = reference,
            idsByName = idsByName,
        ).toNotFound(reference)
    }

    /*
     * Why: an alias of another language can add books the person didn't mean ("jn 22" is also Jonah), so the warning
     * names the book that has the chapter, then one matched by its name in the app language, then the longest one.
     */
    private fun findLikeliestBook(
        matchedBooks: List<BookDataModel>,
        reference: ParsedScriptureReference,
        idsByName: Set<BookId>,
    ): BookDataModel = matchedBooks
        .sortedWith(
            compareByDescending<BookDataModel> { book -> book.chapters.any { it.number == reference.chapterNumber } }
                .thenByDescending { it.id in idsByName }
                .thenByDescending { it.chapters.size },
        ).first()

    private fun getNameKeys(bookNames: Map<BookId, String>): Map<BookId, String> {
        nameKeysCache?.let { (names, keys) -> if (names == bookNames) return keys }
        val keys = bookNames.mapValues { (_, name) -> ScriptureReferenceNormalizer.toBookKey(name) }
        nameKeysCache = bookNames to keys
        return keys
    }

    private fun findBookIdsByAlias(reference: ParsedScriptureReference): Set<BookId> {
        // Why: "sm 3" or "kings 2" typed without the ordinal still mean every numbered book of that name.
        val aliasKeys = if (reference.ordinal == null) {
            listOf(reference.bookKey) + numberedBookOrdinals.map { it + reference.bookKey }
        } else {
            listOf(reference.bookKey)
        }
        return aliasKeys.flatMap { ScriptureBookAliases.byKey[it].orEmpty() }.toSet()
    }

    private fun findBookIdsByName(
        reference: ParsedScriptureReference,
        nameKeys: Map<BookId, String>,
    ): Set<BookId> = nameKeys
        .filter { (_, nameKey) ->
            // Why: "jo 3" also means 1 João 3, so a name typed without its ordinal still matches a numbered book.
            nameKey.startsWith(reference.bookKey) ||
                (reference.ordinal == null && nameKey.dropWhile { it.isDigit() }.startsWith(reference.bookKey))
        }.keys

    private fun BookDataModel.toPassage(reference: ParsedScriptureReference): ScripturePassage? {
        val chapter = chapters.find { it.number == reference.chapterNumber } ?: return null
        val verseCount = chapter.verses.size
        val startVerse = reference.startVerse
        if (startVerse != null && startVerse !in 1..verseCount) return null
        return ScripturePassage(
            bookId = id,
            chapterNumber = chapter.number,
            startVerse = startVerse,
            endVerse = reference.endVerse?.coerceAtMost(verseCount)?.takeIf { it != startVerse },
            isChapterRead = chapter.isRead,
        )
    }

    private fun BookDataModel.toNotFound(reference: ParsedScriptureReference): ScriptureReferenceSearch {
        val chapter = chapters.find { it.number == reference.chapterNumber }
        return if (chapter == null) {
            ScriptureReferenceSearch.ChapterNotFound(
                bookId = id,
                chapterNumber = reference.chapterNumber,
                chapterCount = chapters.size,
            )
        } else {
            ScriptureReferenceSearch.VerseNotFound(
                bookId = id,
                chapterNumber = chapter.number,
                // Why: the chapter exists, so it's the verse that was not found, and a reference reaching here has one.
                verseNumber = reference.startVerse ?: 0,
                verseCount = chapter.verses.size,
            )
        }
    }
}
