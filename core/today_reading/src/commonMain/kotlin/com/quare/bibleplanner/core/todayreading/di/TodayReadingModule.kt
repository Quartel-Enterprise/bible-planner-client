package com.quare.bibleplanner.core.todayreading.di

import com.quare.bibleplanner.core.todayreading.domain.mapper.TodayReadingDaysMapper
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkDueDayRead
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveTodayReadingDays
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.MarkDueDayReadUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveSelectedPlanUseCase
import com.quare.bibleplanner.core.todayreading.domain.usecase.impl.ObserveTodayReadingDaysUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val todayReadingModule = module {
    factoryOf(::TodayReadingDaysMapper)
    factoryOf(::ObserveSelectedPlanUseCase).bind<ObserveSelectedPlan>()
    factoryOf(::ObserveTodayReadingDaysUseCase).bind<ObserveTodayReadingDays>()
    // Why: one instance, so that its lock covers every surface a tap may come from.
    singleOf(::MarkDueDayReadUseCase).bind<MarkDueDayRead>()
}
