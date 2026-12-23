package com.quare.bibleplanner.core.watchlink.di

import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerPairedWatch
import com.quare.bibleplanner.core.watchlink.domain.usecase.impl.AnswerPairedWatchUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: only the phones answer a watch. The watches and the web have no WatchConnectedNotifier to bind.
val pairedWatchModule = module {
    factoryOf(::AnswerPairedWatchUseCase).bind<AnswerPairedWatch>()
}
