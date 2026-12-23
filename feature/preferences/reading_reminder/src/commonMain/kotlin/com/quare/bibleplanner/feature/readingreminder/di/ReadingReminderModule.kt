package com.quare.bibleplanner.feature.readingreminder.di

import com.quare.bibleplanner.feature.readingreminder.presentation.factory.ReadingReminderUiStateFactory
import com.quare.bibleplanner.feature.readingreminder.presentation.viewmodel.ReadingReminderViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val featureReadingReminderModule = module {
    factoryOf(::ReadingReminderUiStateFactory)
    viewModelOf(::ReadingReminderViewModel)
}
