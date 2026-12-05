package com.quare.bibleplanner.feature.bookdetails.di

import androidx.lifecycle.SavedStateHandle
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
            /*
             * Why: only a ViewModel created by a navigation entry gets a saved state from it; SwiftUI and React build
             * theirs with no entry behind it, and an empty one stands in there.
             */
            savedStateHandle = getOrNull() ?: SavedStateHandle(),
            platform = get(),
            route = get(),
            bookGroupMapper = get(),
            requestReviewIfNeeded = get(),
            trackEvent = get(),
            getBookByIdFlow = get(),
        )
    }
}
