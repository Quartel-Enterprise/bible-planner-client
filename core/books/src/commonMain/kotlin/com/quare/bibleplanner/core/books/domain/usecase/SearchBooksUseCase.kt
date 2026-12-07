package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BookSearchCorrection
import com.quare.bibleplanner.core.books.domain.model.BookSearchResult
import com.quare.bibleplanner.core.books.domain.search.NameCloseness
import com.quare.bibleplanner.core.books.domain.search.countEdits
import com.quare.bibleplanner.core.books.domain.search.toSearchText
import com.quare.bibleplanner.core.books.domain.search.toSoundKey
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.math.abs

class SearchBooksUseCase : SearchBooks {
    override fun invoke(
        query: String,
        bookNames: Map<BookId, String>,
    ): BookSearchResult {
        val searchNames = bookNames.entries
            .sortedBy { (bookId, _) -> bookId.ordinal }
            .associate { (bookId, name) -> bookId to name.toSearchText() }
        val typed = query.toSearchText()
        // Why: text made only of punctuation searches for nothing, rather than for every book.
        if (typed.isEmpty() && query.isNotBlank()) {
            return BookSearchResult(
                bookIds = emptyList(),
                correction = null,
            )
        }
        val exactBookIds = searchNames.findBooksContaining(typed)
        // Why: an exact match always wins, so a typo is only looked for when nothing matched as typed.
        if (exactBookIds.isNotEmpty()) {
            return BookSearchResult(
                bookIds = exactBookIds,
                correction = null,
            )
        }
        val closestFirst = searchNames
            .mapNotNull { (bookId, name) -> typed.getClosenessTo(name)?.let { bookId to it } }
            .sortedBy { (_, closeness) -> closeness }
        val (bestBookId, bestCloseness) = closestFirst.firstOrNull() ?: return BookSearchResult(
            bookIds = emptyList(),
            correction = null,
        )
        val bookIds = searchNames.findBooksNamed(searchNames.getValue(bestBookId))
        val alternatives = closestFirst
            .drop(1)
            .filter { (bookId, closeness) -> closeness.edits == bestCloseness.edits && bookId !in bookIds }
            .take(MAX_ALTERNATIVES)
            .map { (bookId, _) -> bookId }
        return BookSearchResult(
            bookIds = bookIds,
            correction = BookSearchCorrection(
                bookId = bestBookId,
                alternatives = alternatives,
            ),
        )
    }

    private fun Map<BookId, String>.findBooksContaining(text: String): List<BookId> = filterValues { name ->
        name.contains(text)
    }.keys.toList()

    // Why: the corrected name brings its numbered books ("joao" → 1 João), not every name that merely contains it.
    private fun Map<BookId, String>.findBooksNamed(name: String): List<BookId> = filterValues { bookName ->
        bookName == name || bookName.endsWith(" $name")
    }.keys.toList()

    private fun String.getClosenessTo(name: String): NameCloseness? {
        val typedLetters = replace(
            oldValue = " ",
            newValue = "",
        )
        val nameLetters = name.replace(
            oldValue = " ",
            newValue = "",
        )
        val allowedEdits = typedLetters.getAllowedEdits()
        if (allowedEdits == 0) return null
        val prefixLengths = (typedLetters.length - 1..typedLetters.length + 1).filter { length ->
            length in 1 until nameLetters.length
        }
        val wholeName = typedLetters.getClosenessTo(
            compared = nameLetters,
            isPrefix = false,
        )
        val prefixes = prefixLengths.map { length ->
            typedLetters.getClosenessTo(
                compared = nameLetters.take(length),
                isPrefix = true,
            )
        }
        return (prefixes + wholeName).min().takeIf { it.edits <= allowedEdits }
    }

    private fun String.getClosenessTo(
        compared: String,
        isPrefix: Boolean,
    ): NameCloseness = NameCloseness(
        edits = minOf(
            countEdits(
                first = this,
                second = compared,
            ),
            countEdits(
                first = toSoundKey(),
                second = compared.toSoundKey(),
            ),
        ),
        dropsTypedLetters = compared.length < length,
        isPrefix = isPrefix,
        lengthGap = abs(compared.length - length),
    )

    // Why: the longer the text, the more slips it can hold and still point at one book; two letters are too few.
    private fun String.getAllowedEdits(): Int = when {
        length < MIN_TYPO_LENGTH -> 0
        length <= SHORT_TEXT_LENGTH -> 1
        length <= MEDIUM_TEXT_LENGTH -> 2
        else -> 3
    }

    private companion object {
        const val MAX_ALTERNATIVES = 3
        const val MIN_TYPO_LENGTH = 3
        const val SHORT_TEXT_LENGTH = 4
        const val MEDIUM_TEXT_LENGTH = 7
    }
}
