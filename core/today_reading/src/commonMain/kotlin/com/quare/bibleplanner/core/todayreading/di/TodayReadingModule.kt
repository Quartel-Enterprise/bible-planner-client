package com.quare.bibleplanner.core.todayreading.di

import com.quare.bibleplanner.core.todayreading.domain.mapper.TodayReadingDaysMapper
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkDueDayRead
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveTodayReadingDays
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.MarkDueDayReadUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveSelectedPlanUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveTodayReadingDaysUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val todayReadingModule = module {
    factoryOf(::TodayReadingDaysMapper)
    factoryOf(::ObserveSelectedPlanUseCase).bind<ObserveSelectedPlan>()
    factoryOf(::ObserveTodayReadingDaysUseCase).bind<ObserveTodayReadingDays>()
    factoryOf(::MarkDueDayReadUseCase).bind<MarkDueDayRead>()
}
