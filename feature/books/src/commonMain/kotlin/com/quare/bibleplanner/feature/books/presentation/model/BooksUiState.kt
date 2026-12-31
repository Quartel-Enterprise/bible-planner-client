package com.quare.bibleplanner.feature.books.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel

sealed interface BooksUiState {
    data object Loading : BooksUiState

    data class Success(
        val books: List<BookPresentationModel>,
        val filteredBooks: List<BookPresentationModel>,
        val selectedTestamentFilter: BookTestamentFilter,
        val searchQuery: String,
        val highlightQuery: String,
        val searchCorrection: SearchCorrectionModel<BookId>?,
        val referencePassages: List<BookPassageModel>,
        val referenceNotice: BookReferenceNoticeModel?,
        val voiceSearch: BookVoiceSearchState,
        // Why: null where there is nothing to choose: one input, or a platform that routes the microphone itself.
        val microphonePicker: BookMicrophonePickerModel?,
        val visibleGroups: List<BookGroupPresentationModel>,
        val filterOptions: List<FilterOptionModel<BookFilterType>>,
        val shouldShowTestamentToggle: Boolean,
        val isFilterMenuVisible: Boolean,
        val isSortMenuVisible: Boolean,
        val isTestamentMenuVisible: Boolean,
        val sortOrder: NameSortOrder?,
        val layoutFormat: BookLayoutFormat,
        // Why: the person's switch. The system's request for less motion is for each UI to add.
        val areCoverAnimationsEnabled: Boolean,
    ) : BooksUiState
}
