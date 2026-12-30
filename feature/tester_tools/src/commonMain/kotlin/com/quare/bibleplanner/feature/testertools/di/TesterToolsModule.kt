package com.quare.bibleplanner.feature.testertools.di

import com.quare.bibleplanner.feature.testertools.data.datasource.TesterActionsRemoteDataSource
import com.quare.bibleplanner.feature.testertools.data.datasource.TesterActionsRemoteDataSourceImpl
import com.quare.bibleplanner.feature.testertools.data.mapper.TesterActionsMapper
import com.quare.bibleplanner.feature.testertools.data.repository.TesterActionsRepositoryImpl
import com.quare.bibleplanner.feature.testertools.domain.repository.TesterActionsRepository
import com.quare.bibleplanner.feature.testertools.domain.usecase.RunTesterAction
import com.quare.bibleplanner.feature.testertools.domain.usecase.impl.RunTesterActionUseCase
import com.quare.bibleplanner.feature.testertools.presentation.viewmodel.TesterToolsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val testerToolsModule = module {
    factoryOf(::TesterActionsRemoteDataSourceImpl).bind<TesterActionsRemoteDataSource>()
    factoryOf(::TesterActionsMapper)
    factoryOf(::TesterActionsRepositoryImpl).bind<TesterActionsRepository>()
    factoryOf(::RunTesterActionUseCase).bind<RunTesterAction>()
    viewModelOf(::TesterToolsViewModel)
}
