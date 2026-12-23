package com.quare.bibleplanner.core.watch.di

import com.quare.bibleplanner.core.watch.domain.usecase.ObserveQueuedMarks
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveQueuedMarksUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlanUseCase
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompletePresenter
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayPresenter
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: a presenter takes the CoroutineScope of the screen showing it, and its day if any, as Koin parameters.
val watchModule = module {
    factoryOf(::ObserveWatchPlanUseCase).bind<ObserveWatchPlan>()
    factoryOf(::ObserveQueuedMarksUseCase).bind<ObserveQueuedMarks>()
    factoryOf(::WatchTodayPresenter)
    factoryOf(::WatchDayCompletePresenter)
}
