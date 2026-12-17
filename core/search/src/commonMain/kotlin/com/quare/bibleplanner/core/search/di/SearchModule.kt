package com.quare.bibleplanner.core.search.di

import com.quare.bibleplanner.core.search.domain.usecase.MatchNames
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val searchModule = module {
    factoryOf(::MatchNamesUseCase).bind<MatchNames>()
}
