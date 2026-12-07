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
                searchedText = typed,
            )
        }
        val typedLetters = typed.replace(
            oldValue = " ",
            newValue = "",
        )
        // Why: "1john" is spelled right, just without the space, so it matches exactly rather than as a typo.
        val exactBookIds = searchNames.findBooksContaining(typed).ifEmpty {
            searchNames.findBooksContaining(
                text = typedLetters,
                ignoreSpaces = true,
            )
        }
        // Why: an exact match always wins, so a typo is only looked for when nothing matched as typed.
        if (exactBookIds.isNotEmpty()) {
            return BookSearchResult(
                bookIds = exactBookIds,
                correction = null,
                searchedText = typed,
            )
        }
        val allowedEdits = typedLetters.getAllowedEdits()
        if (allowedEdits == 0) {
            return BookSearchResult(
                bookIds = emptyList(),
                correction = null,
                searchedText = typed,
            )
        }
        val typedSoundKey = typedLetters.toSoundKey()
        val closestFirst = searchNames
            .mapNotNull { (bookId, name) ->
                typedLetters
                    .getClosenessTo(
                        typedSoundKey = typedSoundKey,
                        name = name,
                    ).takeIf { closeness -> closeness.edits <= allowedEdits }
                    ?.let { closeness -> bookId to closeness }
            }.sortedBy { (_, closeness) -> closeness }
        val (bestBookId, bestCloseness) = closestFirst.firstOrNull() ?: return BookSearchResult(
            bookIds = emptyList(),
            correction = null,
            searchedText = typed,
        )
        val bookIds = searchNames.findBooksNamed(searchNames.getValue(bestBookId))
        val alternatives = closestFirst
            .drop(1)
            .filter { (bookId, closeness) -> closeness.edits == bestCloseness.edits && bookId !in bookIds }
            .map { (bookId, _) -> bookId }
        return BookSearchResult(
            bookIds = bookIds,
            correction = BookSearchCorrection(
                bookId = bestBookId,
                alternatives = alternatives,
            ),
            searchedText = typed,
        )
    }

    private fun Map<BookId, String>.findBooksContaining(
        text: String,
        ignoreSpaces: Boolean = false,
    ): List<BookId> = filterValues { name ->
        val comparedName = if (ignoreSpaces) {
            name.replace(
                oldValue = " ",
                newValue = "",
            )
        } else {
            name
        }
        comparedName.contains(text)
    }.keys.toList()

    // Why: the corrected name brings its numbered books ("joao" → 1 João), not every name that merely contains it.
    private fun Map<BookId, String>.findBooksNamed(name: String): List<BookId> = filterValues { bookName ->
        bookName == name || bookName.endsWith(" $name")
    }.keys.toList()

    private fun String.getClosenessTo(
        typedSoundKey: String,
        name: String,
    ): NameCloseness {
        val nameLetters = name.replace(
            oldValue = " ",
            newValue = "",
        )
        val prefixLengths = (length - 1..length + 1).filter { prefixLength ->
            prefixLength in 1 until nameLetters.length
        }
        val wholeName = getClosenessTo(
            typedSoundKey = typedSoundKey,
            compared = nameLetters,
            isPrefix = false,
        )
        val prefixes = prefixLengths.map { prefixLength ->
            getClosenessTo(
                typedSoundKey = typedSoundKey,
                compared = nameLetters.take(prefixLength),
                isPrefix = true,
            )
        }
        return (prefixes + wholeName).min()
    }

    private fun String.getClosenessTo(
        typedSoundKey: String,
        compared: String,
        isPrefix: Boolean,
    ): NameCloseness = NameCloseness(
        edits = minOf(
            countEdits(
                first = this,
                second = compared,
            ),
            countEdits(
                first = typedSoundKey,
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
        const val MIN_TYPO_LENGTH = 3
        const val SHORT_TEXT_LENGTH = 4
        const val MEDIUM_TEXT_LENGTH = 7
    }
}
