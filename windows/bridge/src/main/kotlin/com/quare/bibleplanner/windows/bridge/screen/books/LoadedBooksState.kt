package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.windows.bridge.screen.search.SearchCorrectionState
import kotlinx.serialization.Serializable

/*
 * Why: while a search, filter or sort is active, showsGroups is false and the app shows filteredBooks as one list.
 * highlightQuery is the part of the names to mark, and a null sortOrder is the Bible's own order.
 */
@Serializable
internal data class LoadedBooksState(
    val testament: BookTestamentFilter,
    val searchQuery: String,
    val highlightQuery: String,
    val searchCorrection: SearchCorrectionState?,
    val passages: List<BookPassageState>,
    val referenceNotice: ReferenceNoticeState?,
    val showsGroups: Boolean,
    val groups: List<BookGroupState>,
    val filteredBooks: List<BookState>,
    val filters: List<BookFilterType>,
    val sortOrder: NameSortOrder?,
    val layout: BookLayoutFormat,
    val areCoverAnimationsEnabled: Boolean,
)
