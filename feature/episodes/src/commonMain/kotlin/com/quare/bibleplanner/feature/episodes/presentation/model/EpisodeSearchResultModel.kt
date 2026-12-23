package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel

/*
 * Why: books are the series the search keeps; a reference fills episodes (those covering its chapter) or notice (a
 * chapter or verse the book doesn't have), and a typo fills correction, alone or with either.
 */
internal data class EpisodeSearchResultModel(
    val books: List<EpisodeBookUiModel>,
    val episodes: List<EpisodeSearchEpisodeUiModel>,
    val notice: BookReferenceNoticeModel?,
    val correction: SearchCorrectionModel<BookId>?,
    val isReference: Boolean,
)
