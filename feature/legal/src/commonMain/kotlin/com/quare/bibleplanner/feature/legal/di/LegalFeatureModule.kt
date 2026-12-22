package com.quare.bibleplanner.feature.legal.di

import com.quare.bibleplanner.feature.legal.presentation.viewmodel.LegalDocumentViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val featureLegalModule = module {
    viewModelOf(::LegalDocumentViewModel)
}
