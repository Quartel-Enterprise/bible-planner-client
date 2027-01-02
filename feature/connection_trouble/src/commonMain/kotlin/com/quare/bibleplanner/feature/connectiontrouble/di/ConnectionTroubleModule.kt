package com.quare.bibleplanner.feature.connectiontrouble.di

import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionNoticeMemory
import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionNoticeViewModel
import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionTroubleViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val connectionTroubleModule = module {
    singleOf(::ConnectionNoticeMemory)
    viewModelOf(::ConnectionNoticeViewModel)
    viewModelOf(::ConnectionTroubleViewModel)
}
