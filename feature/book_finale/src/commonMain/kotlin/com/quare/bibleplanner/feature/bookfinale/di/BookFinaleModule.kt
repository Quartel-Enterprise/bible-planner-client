package com.quare.bibleplanner.feature.bookfinale.di

import com.quare.bibleplanner.feature.bookfinale.presentation.viewmodel.BookFinaleViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val bookFinaleModule = module {
    viewModelOf(::BookFinaleViewModel)
}
