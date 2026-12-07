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

    override fun invoke(
        query: String,
        books: List<BookDataModel>,
        bookNames: Map<BookId, String>,
    ): ScriptureReferenceSearch? {
        val reference = ScriptureReferenceParser.parse(query) ?: return null
        val matchedBookIds = findBookIds(
            reference = reference,
            bookNames = bookNames,
        )
        val matchedBooks = books
            .filter { it.id in matchedBookIds }
            .sortedBy { it.id.ordinal }
        if (matchedBooks.isEmpty()) return null
        val passages = matchedBooks.mapNotNull { book -> book.toPassage(reference) }
        if (passages.isNotEmpty()) return ScriptureReferenceSearch.Passages(passages)
        return matchedBooks.first().toNotFound(reference)
    }

    private fun findBookIds(
        reference: ParsedScriptureReference,
        bookNames: Map<BookId, String>,
    ): Set<BookId> {
        // Why: "sm 3" or "kings 2" typed without the ordinal still mean every numbered book of that name.
        val aliasKeys = if (reference.ordinal == null) {
            listOf(reference.bookKey) + numberedBookOrdinals.map { it + reference.bookKey }
        } else {
            listOf(reference.bookKey)
        }
        val byAlias = aliasKeys.flatMap { ScriptureBookAliases.byKey[it].orEmpty() }.toSet()
        val byNameStart = bookNames
            .filter { (_, name) ->
                val nameKey = ScriptureReferenceNormalizer.toBookKey(name)
                // Why: "jo 3" also means 1 João 3, so a name typed without its ordinal still matches a numbered book.
                nameKey.startsWith(reference.bookKey) ||
                    (reference.ordinal == null && nameKey.dropWhile { it.isDigit() }.startsWith(reference.bookKey))
            }.keys
        return byAlias + byNameStart
    }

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
                chapterCount = chapters.size,
            )
        } else {
            ScriptureReferenceSearch.VerseNotFound(
                bookId = id,
                chapterNumber = chapter.number,
                verseCount = chapter.verses.size,
            )
        }
    }
}
