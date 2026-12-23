package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.model.reference.toTitle
import com.quare.bibleplanner.core.books.domain.reference.ScriptureReferenceParser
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
                bookNames = names,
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
        if (isOfUnlistedBook) {
            return nameResult
                .copy(
                    ids = emptySet(),
                    correction = null,
                ).toResult(
                    reference = null,
                    names = names,
                )
        }

        fun findIn(bookId: BookId): ScriptureReferenceSearch? = findScripturePassages(
            query = "${names[bookId]} ${referenceText.numbersText}",
            books = listedBooks.filter { book -> book.id == bookId },
            bookNames = names,
        )
        return nameResult.toResult(
            reference = nameResult.findClosestReference(::findIn),
            names = names.mapValues { (bookId, name) ->
                val isNamedInCorrection = nameResult.correction?.let { correction ->
                    bookId in nameResult.ids || bookId in correction.alternatives
                } == true
                val passage = if (isNamedInCorrection) findIn(bookId)?.passages?.firstOrNull() else null
                passage?.toTitle(name) ?: name
            },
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
    ): BookSearchResult = BookSearchResult(
        ids = reference?.bookIds ?: ids,
        reference = reference,
        correction = correction,
        names = names,
        pinnedName = pinnedName,
        searchedText = searchedText,
    )

    private val ScriptureReferenceSearch.passages: List<ScripturePassage>
        get() = (this as? ScriptureReferenceSearch.Passages)?.passages.orEmpty()

    private val ScriptureReferenceSearch.bookIds: Set<BookId>
        get() = when (this) {
            is ScriptureReferenceSearch.Passages -> passages.map { passage -> passage.bookId }.toSet()
            is ScriptureReferenceSearch.ChapterNotFound -> setOf(bookId)
            is ScriptureReferenceSearch.VerseNotFound -> setOf(bookId)
        }
}
