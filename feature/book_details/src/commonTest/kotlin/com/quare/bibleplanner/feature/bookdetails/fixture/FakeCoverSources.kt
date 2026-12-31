package com.quare.bibleplanner.feature.bookdetails.fixture

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsCovers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

/*
 * What core/covers answers, for a test to set. A null areCoversEnabled is a flag that hasn't answered yet. The states and
 * the passages are kept by book, so a page that asks for another book's gets nothing.
 */
internal class FakeCoverSources(
    areCoversEnabled: Boolean?,
    areAnimationsEnabled: Boolean,
    states: List<BookCoverState>,
    passages: List<ScripturePassage>,
) {
    val coversEnabled = MutableStateFlow(areCoversEnabled)
    val animationsEnabled = MutableStateFlow(areAnimationsEnabled)
    val states = MutableStateFlow(states)
    val passages = MutableStateFlow(passages)

    fun createCovers(): BookDetailsCovers = BookDetailsCovers(
        observeCoversEnabled = { coversEnabled.filterNotNull() },
        observeBookCoverState = { bookId -> states.map { all -> all.find { it.bookId == bookId } } },
        observeCoverAnimationsEnabled = { animationsEnabled },
        observeCoverPassages = { bookId -> passages.map { all -> all.filter { it.bookId == bookId } } },
    )
}
