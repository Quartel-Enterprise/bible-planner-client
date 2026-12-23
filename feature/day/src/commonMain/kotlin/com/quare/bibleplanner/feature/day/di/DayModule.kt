package com.quare.bibleplanner.feature.day.di

import com.quare.bibleplanner.core.books.domain.usecase.GetBooksFlowUseCase
import com.quare.bibleplanner.feature.day.domain.GetLatestSelectableDateUseCase
import com.quare.bibleplanner.feature.day.domain.mapper.LocalDateTimeToDateMapper
import com.quare.bibleplanner.feature.day.domain.model.DayUseCases
import com.quare.bibleplanner.feature.day.domain.usecase.CalculateAllChaptersReadStatusUseCase
import com.quare.bibleplanner.feature.day.domain.usecase.GetDayDetailsUseCase
import com.quare.bibleplanner.feature.day.domain.usecase.IsChapterReadStatusUseCase
import com.quare.bibleplanner.feature.day.domain.usecase.ShouldBlockAddNotesUseCase
import com.quare.bibleplanner.feature.day.domain.usecase.ToggleChapterReadStatusUseCase
import com.quare.bibleplanner.feature.day.domain.usecase.UpdateChapterReadStatusUseCase
import com.quare.bibleplanner.feature.day.domain.usecase.UpdateDayReadTimestampUseCase
import com.quare.bibleplanner.feature.day.domain.usecase.UpdateDayReadTimestampWithDateAndTimeUseCase
import com.quare.bibleplanner.feature.day.presentation.factory.DayUiStateFlowFactory
import com.quare.bibleplanner.feature.day.presentation.mapper.DeleteRouteNotesMapper
import com.quare.bibleplanner.feature.day.presentation.mapper.ReadDateFormatter
import com.quare.bibleplanner.feature.day.presentation.viewmodel.DayViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val dayModule = module {
    factoryOf(::GetDayDetailsUseCase)
    factoryOf(::GetBooksFlowUseCase)
    factoryOf(::UpdateChapterReadStatusUseCase)
    factoryOf(::UpdateDayReadTimestampUseCase)
    factoryOf(::IsChapterReadStatusUseCase)
    factoryOf(::CalculateAllChaptersReadStatusUseCase)
    factoryOf(::ToggleChapterReadStatusUseCase)
    factoryOf(::UpdateDayReadTimestampWithDateAndTimeUseCase)
    factoryOf(::GetLatestSelectableDateUseCase)
    factoryOf(::LocalDateTimeToDateMapper)
    factoryOf(::ShouldBlockAddNotesUseCase)

    factoryOf(::DayUseCases)

    factoryOf(::DayUiStateFlowFactory)
    factoryOf(::ReadDateFormatter)
    factoryOf(::DeleteRouteNotesMapper)

    viewModelOf(::DayViewModel)
}
