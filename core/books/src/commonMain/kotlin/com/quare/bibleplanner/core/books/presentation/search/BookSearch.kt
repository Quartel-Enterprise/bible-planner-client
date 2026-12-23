package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.model.reference.passages
import com.quare.bibleplanner.core.books.domain.model.reference.toTitle
import com.quare.bibleplanner.core.books.domain.reference.ScriptureReferenceParser
import com.quare.bibleplanner.core.books.domain.reference.toReferenceSearch
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassages
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.NameSearchResult

/*
 * Why: the search the Books and Episodes tabs share: by name, by reference, or by a reference whose book is
 * misspelled ("gnesis 2"), which keeps its chapter and verses on the closest book. It holds the pinned suggestion,
 * so each ViewModel gets its own.
 */
class BookSearch(
    private val nameSearch: BookNameSearch,
    private val findScripturePassages: FindScripturePassages,
) {
    fun pin(bookId: BookId) {
        nameSearch.pin(bookId)
    }

    fun unpin() {
        nameSearch.unpin()
    }

    // Why: names are the books the screen lists, while books and allNames are the whole Bible, listed or not.
    fun search(
        query: String,
        names: Map<BookId, String>,
        books: List<BookDataModel>,
        allNames: Map<BookId, String>,
    ): BookSearchResult {
        val listedBooks = books.filter { book -> book.id in names }
        val referenceText = ScriptureReferenceParser.splitOrNull(query)
        val nameResult = nameSearch.search(
            query = referenceText?.bookText ?: query,
            names = names,
        )
        if (referenceText == null) {
            return nameResult.toResult(
                reference = null,
                names = names,
            )
        }
        // Why: a tapped suggestion ("Jó 3") means that book alone, not every one whose name starts the same.
        val typedReference = if (nameResult.pinnedName == null) {
            findScripturePassages(
                query = query,
                books = listedBooks,
                // Why: the same names as the lookup below, since the use case keeps the keys of one map only.
                bookNames = allNames,
            )
        } else {
            null
        }
        // Why: a reference that names its books, even by an abbreviation, needs no closest name.
        if (typedReference != null) {
            return nameResult.copy(correction = null).toResult(
                reference = typedReference,
                names = names,
            )
        }

        // Why: "Judas 1" names a book spelled right that the screen doesn't list, so it is no typo of "Lucas".
        val isOfUnlistedBook = nameResult.pinnedName == null &&
            names.keys != allNames.keys &&
            findScripturePassages(
                query = query,
                books = books,
                bookNames = allNames,
            ) != null
        // Why: a letter or two inside a name ("u 3" in "Lucas") is in too many books to mean any of them.
        val isTooShort = nameResult.pinnedName == null &&
            nameResult.correction == null &&
            referenceText.bookText.count { it.isLetter() } < MIN_FRAGMENT_LENGTH
        if (isOfUnlistedBook || isTooShort) {
            return nameResult
                .copy(
                    ids = emptySet(),
                    correction = null,
                ).toResult(
                    reference = null,
                    names = names,
                )
        }

        // Why: the closest reference and the names the correction shows read the same books, so each is searched once.
        val searchedIds = nameResult.ids + nameResult.correction?.alternatives.orEmpty()
        val referencesById = listedBooks
            .filter { book -> book.id in searchedIds }
            .associate { book -> book.id to book.toReferenceSearch(referenceText.reference) }
        return nameResult.toResult(
            reference = nameResult.findClosestReference(referencesById::get),
            names = if (nameResult.correction == null) {
                names
            } else {
                names.mapValues { (bookId, name) ->
                    referencesById[bookId]?.passages?.firstOrNull()?.toTitle(name) ?: name
                }
            },
            idsWithPassage = referencesById.filterValues { reference -> reference.passages.isNotEmpty() }.keys,
        )
    }

    private fun NameSearchResult<BookId>.findClosestReference(
        findIn: (BookId) -> ScriptureReferenceSearch?,
    ): ScriptureReferenceSearch? {
        val references = ids.mapNotNull(findIn)
        val passages = references.flatMap { reference -> reference.passages }
        if (passages.isNotEmpty()) return ScriptureReferenceSearch.Passages(passages)
        // Why: none has what was typed, so the warning is about the closest book, or one that has the chapter at least.
        return correction?.id?.let(findIn)
            ?: references.find { reference -> reference is ScriptureReferenceSearch.VerseNotFound }
            ?: references.firstOrNull()
    }

    private fun NameSearchResult<BookId>.toResult(
        reference: ScriptureReferenceSearch?,
        names: Map<BookId, String>,
        idsWithPassage: Set<BookId> = reference
            ?.passages
            .orEmpty()
            .map { passage -> passage.bookId }
            .toSet(),
    ): BookSearchResult = BookSearchResult(
        ids = reference?.bookIds ?: ids,
        reference = reference,
        correction = correction,
        names = names,
        idsWithPassage = idsWithPassage,
        pinnedName = pinnedName,
        searchedText = searchedText,
    )

    private val ScriptureReferenceSearch.bookIds: Set<BookId>
        get() = when (this) {
            is ScriptureReferenceSearch.Passages -> passages.map { passage -> passage.bookId }.toSet()
            is ScriptureReferenceSearch.ChapterNotFound -> setOf(bookId)
            is ScriptureReferenceSearch.VerseNotFound -> setOf(bookId)
        }

    private companion object {
        const val MIN_FRAGMENT_LENGTH = 3
    }
}
