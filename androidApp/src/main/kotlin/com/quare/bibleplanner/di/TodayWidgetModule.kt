package com.quare.bibleplanner.di

import com.quare.bibleplanner.widget.IsTodayWidgetPlaced
import com.quare.bibleplanner.widget.KeepTodayWidgetCurrent
import com.quare.bibleplanner.widget.ObserveTodayWidgetUiState
import com.quare.bibleplanner.widget.ScheduleWidgetSync
import com.quare.bibleplanner.widget.TodayWidgetContentMapper
import com.quare.bibleplanner.widget.TodayWidgetMidnightAlarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal val todayWidgetModule: Module = module {
    factoryOf(::IsTodayWidgetPlaced)
    factoryOf(::TodayWidgetContentMapper)
    factoryOf(::TodayWidgetMidnightAlarm)
    factoryOf(::ScheduleWidgetSync)
    // Why: one instance, so a new date reaches every drawing being collected.
    singleOf(::ObserveTodayWidgetUiState)
    single {
        KeepTodayWidgetCurrent(
            context = get(),
            coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            isTodayWidgetPlaced = get(),
            observeTodayWidgetUiState = get(),
            midnightAlarm = get(),
        )
    }
}
