package com.quare.bibleplanner.feature.reportaicontent.di

import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.LoadReportEmailTexts
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.LoadReportReference
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.ReportMailtoFactory
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.impl.LoadReportEmailTextsImpl
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.impl.LoadReportReferenceImpl
import com.quare.bibleplanner.feature.reportaicontent.presentation.viewmodel.ReportAiContentViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val reportAiContentModule = module {
    factoryOf(::LoadReportReferenceImpl).bind<LoadReportReference>()
    factoryOf(::LoadReportEmailTextsImpl).bind<LoadReportEmailTexts>()
    factoryOf(::ReportMailtoFactory)
    viewModelOf(::ReportAiContentViewModel)
}
