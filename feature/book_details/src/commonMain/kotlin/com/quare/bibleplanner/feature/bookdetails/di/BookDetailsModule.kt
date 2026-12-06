package com.quare.bibleplanner.feature.bookdetails.di

import androidx.lifecycle.SavedStateHandle
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.scope.Scope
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
            trackEvent = get(),
            getBookByIdFlow = get(),
        )
    }
}

/*
 * Why: only a ViewModel created by a navigation entry gets a saved state from it. SwiftUI and React build theirs
 * with no entry behind it (nothing is defined to ask for), and an owner without a saved state registry makes the
 * handle's creation throw; an empty one stands in for both, since nothing is restored there anyway.
 */
private fun Scope.getSavedStateHandleOrEmpty(): SavedStateHandle = try {
    getOrNull<SavedStateHandle>()
} catch (_: IllegalArgumentException) {
    null
} ?: SavedStateHandle()
