package com.quare.bibleplanner.feature.books.di

import com.quare.bibleplanner.core.books.presentation.search.BookVoiceSearch
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.feature.books.presentation.mapper.BookCategorizationMapper
import com.quare.bibleplanner.feature.books.presentation.mapper.BookPresentationMapper
import com.quare.bibleplanner.feature.books.presentation.model.booksVoiceSearchAnalytics
import com.quare.bibleplanner.feature.books.presentation.viewmodel.BookReferenceSearcher
import com.quare.bibleplanner.feature.books.presentation.viewmodel.BooksViewModel
import com.quare.bibleplanner.feature.books.presentation.viewmodel.LoadBookNames
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val featureBooksModule = module {
    viewModelOf(::BooksViewModel)
    factory { LoadBookNames { getBookNames() } }
    factoryOf(::BookCategorizationMapper)
    factoryOf(::BookPresentationMapper)
    factoryOf(::BookReferenceSearcher)
    factory {
        BookVoiceSearch(
            booksRepository = get(),
            trackEvent = get(),
            analytics = booksVoiceSearchAnalytics,
        )
    }
}
