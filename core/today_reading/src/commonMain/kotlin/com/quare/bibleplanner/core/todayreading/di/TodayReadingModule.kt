package com.quare.bibleplanner.core.todayreading.di

import com.quare.bibleplanner.core.todayreading.domain.mapper.TodayReadingDaysMapper
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkDueDayRead
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkTodayWidgetDay
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveTodayReading
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveTodayReadingDays
import com.quare.bibleplanner.core.todayreading.domain.usecase.OpenDayToRead
import com.quare.bibleplanner.core.todayreading.domain.usecase.OpenTodayWidget
import com.quare.bibleplanner.core.todayreading.domain.usecase.PrepareReadingData
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.MarkDueDayReadUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.MarkTodayWidgetDayUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveSelectedPlanUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveTodayReadingDaysUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveTodayReadingUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.OpenDayToReadUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.OpenTodayWidgetUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.PrepareReadingDataUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val todayReadingModule = module {
    factoryOf(::TodayReadingDaysMapper)
    factoryOf(::ObserveSelectedPlanUseCase).bind<ObserveSelectedPlan>()
    factoryOf(::ObserveTodayReadingUseCase).bind<ObserveTodayReading>()
    factoryOf(::ObserveTodayReadingDaysUseCase).bind<ObserveTodayReadingDays>()
    factoryOf(::MarkDueDayReadUseCase).bind<MarkDueDayRead>()
    factoryOf(::PrepareReadingDataUseCase).bind<PrepareReadingData>()
    factoryOf(::MarkTodayWidgetDayUseCase).bind<MarkTodayWidgetDay>()
    factoryOf(::OpenDayToReadUseCase).bind<OpenDayToRead>()
    factoryOf(::OpenTodayWidgetUseCase).bind<OpenTodayWidget>()
}
