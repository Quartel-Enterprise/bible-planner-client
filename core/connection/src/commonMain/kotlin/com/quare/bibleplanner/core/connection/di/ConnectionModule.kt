package com.quare.bibleplanner.core.connection.di

import com.quare.bibleplanner.core.connection.data.ConnectionHealth
import com.quare.bibleplanner.core.connection.data.ConnectionOutcomes
import com.quare.bibleplanner.core.connection.data.SiteNetworkProbe
import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import com.quare.bibleplanner.core.connection.domain.usecase.DiagnoseMissingAnswer
import com.quare.bibleplanner.core.connection.domain.usecase.DiagnoseMissingAnswerUseCase
import com.quare.bibleplanner.core.connection.domain.usecase.HasWrongClock
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixedUseCase
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.connection.domain.usecase.ProbeNetwork
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module
import kotlin.time.TimeSource

internal expect val platformConnectionModule: Module

val connectionModule = module {
    includes(platformConnectionModule)
    singleOf(::ConnectionOutcomes) binds arrayOf(
        ConnectionOutcomeRecorder::class,
        HasWrongClock::class,
    )
    singleOf(::ConnectionHealth).bind<ObserveConnectionTrouble>()
    factory<ProbeNetwork> {
        SiteNetworkProbe(
            httpClient = get(),
            timeSource = TimeSource.Monotonic,
        )
    }
    factoryOf(::DiagnoseMissingAnswerUseCase).bind<DiagnoseMissingAnswer>()
    single<ObserveConnectionFixed> {
        ObserveConnectionFixedUseCase(
            networkConnectivityObserver = get(),
            observeConnectionTrouble = get(),
            checkConnection = get(),
            timeSource = TimeSource.Monotonic,
        )
    }
}
