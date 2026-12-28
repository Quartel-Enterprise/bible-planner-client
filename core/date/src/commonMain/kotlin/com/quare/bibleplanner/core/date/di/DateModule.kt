package com.quare.bibleplanner.core.date.di

import com.quare.bibleplanner.core.date.ConvertTimestampToDatePickerInitialDateUseCase
import com.quare.bibleplanner.core.date.ConvertUtcDateToLocalDateUseCase
import com.quare.bibleplanner.core.date.GetFinalTimestampAfterEditionUseCase
import com.quare.bibleplanner.core.date.GetToday
import com.quare.bibleplanner.core.date.GetTodayUseCase
import com.quare.bibleplanner.core.date.HasCooldownElapsedUseCase
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.date.LocalDateTimeProviderImpl
import com.quare.bibleplanner.core.date.ObserveToday
import com.quare.bibleplanner.core.date.ObserveTodayUseCase
import com.quare.bibleplanner.core.date.SystemTimeZoneProvider
import com.quare.bibleplanner.core.date.TimeZoneProvider
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val dateModule = module {
    includes(platformDateModule)
    factoryOf(::LocalDateTimeProviderImpl).bind<LocalDateTimeProvider>()
    singleOf(::SystemTimeZoneProvider).bind<TimeZoneProvider>()
    factoryOf(::GetTodayUseCase).bind<GetToday>()
    factoryOf(::ObserveTodayUseCase).bind<ObserveToday>()
    factoryOf(::GetFinalTimestampAfterEditionUseCase)
    factoryOf(::HasCooldownElapsedUseCase)
    factoryOf(::ConvertUtcDateToLocalDateUseCase)
    factoryOf(::ConvertTimestampToDatePickerInitialDateUseCase)
}

internal expect val platformDateModule: Module
