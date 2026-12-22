package com.quare.bibleplanner.feature.mobileapp.di

import com.quare.bibleplanner.feature.mobileapp.presentation.viewmodel.MobileAppViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val featureMobileAppModule = module {
    viewModelOf(::MobileAppViewModel)
}
