package com.quare.bibleplanner.core.aicontentreport.di

import com.quare.bibleplanner.core.aicontentreport.data.datasource.AiContentReportRemoteDataSource
import com.quare.bibleplanner.core.aicontentreport.data.datasource.AiContentReportRemoteDataSourceImpl
import com.quare.bibleplanner.core.aicontentreport.data.mapper.AiContentReportFailureMapper
import com.quare.bibleplanner.core.aicontentreport.data.mapper.AiContentReportRequestMapper
import com.quare.bibleplanner.core.aicontentreport.data.repository.AiContentReportRepositoryImpl
import com.quare.bibleplanner.core.aicontentreport.domain.repository.AiContentReportRepository
import com.quare.bibleplanner.core.aicontentreport.domain.usecase.ObserveReportedAiContent
import com.quare.bibleplanner.core.aicontentreport.domain.usecase.SendAiContentReport
import com.quare.bibleplanner.core.aicontentreport.domain.usecase.impl.ObserveReportedAiContentUseCase
import com.quare.bibleplanner.core.aicontentreport.domain.usecase.impl.SendAiContentReportUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val aiContentReportModule = module {
    factoryOf(::AiContentReportRemoteDataSourceImpl).bind<AiContentReportRemoteDataSource>()
    factoryOf(::AiContentReportRequestMapper)
    factoryOf(::AiContentReportFailureMapper)
    singleOf(::AiContentReportRepositoryImpl).bind<AiContentReportRepository>()
    factoryOf(::SendAiContentReportUseCase).bind<SendAiContentReport>()
    factoryOf(::ObserveReportedAiContentUseCase).bind<ObserveReportedAiContent>()
}
