package com.quare.bibleplanner.feature.bookdetails.di

import com.quare.bibleplanner.core.presentation.di.getSavedStateHandleOrEmpty
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsCovers
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val bookDetailsModule = module {
    factoryOf(::BookDetailsCovers)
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
            trackEvent = get(),
            getBookByIdFlow = get(),
            covers = get(),
            bookFinales = get(),
            finalePlayerFactory = get(),
        )
    }
}
