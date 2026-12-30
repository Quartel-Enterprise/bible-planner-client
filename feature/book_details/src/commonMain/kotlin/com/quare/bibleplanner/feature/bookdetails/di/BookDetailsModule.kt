package com.quare.bibleplanner.feature.bookdetails.di

import com.quare.bibleplanner.core.presentation.di.getSavedStateHandleOrEmpty
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val bookDetailsModule = module {
    viewModel {
        BookDetailsViewModel(
            booksRepository = get(),
            markBookRead = get(),
            requestLoginNudgeIfNeeded = get(),
            navigator = get(),
            savedStateHandle = getSavedStateHandleOrEmpty(),
            platform = get(),
            route = get(),
            bookGroupMapper = get(),
            requestReviewIfNeeded = get(),
            ownReadingMarks = get(),
            trackEvent = get(),
            getBookByIdFlow = get(),
        )
    }
}
