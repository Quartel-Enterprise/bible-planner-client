package com.quare.bibleplanner.core.connection.di

import com.quare.bibleplanner.core.connection.data.ConnectionHealth
import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.binds
import org.koin.dsl.module

val connectionModule = module {
    singleOf(::ConnectionHealth) binds arrayOf(
        ConnectionOutcomeRecorder::class,
        ObserveConnectionTrouble::class,
    )
}
