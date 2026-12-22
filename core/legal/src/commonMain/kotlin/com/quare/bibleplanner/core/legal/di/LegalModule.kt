package com.quare.bibleplanner.core.legal.di

import com.quare.bibleplanner.core.legal.data.datasource.FileLegalLocalDataSource
import com.quare.bibleplanner.core.legal.data.datasource.LegalLocalDataSource
import com.quare.bibleplanner.core.legal.data.datasource.LegalRemoteDataSource
import com.quare.bibleplanner.core.legal.data.datasource.SiteLegalRemoteDataSource
import com.quare.bibleplanner.core.legal.data.mapper.LegalLanguageMapper
import com.quare.bibleplanner.core.legal.data.parser.LegalDocumentParser
import com.quare.bibleplanner.core.legal.data.parser.LegalDocumentParserImpl
import com.quare.bibleplanner.core.legal.data.repository.LegalRepositoryImpl
import com.quare.bibleplanner.core.legal.domain.repository.LegalRepository
import com.quare.bibleplanner.core.legal.domain.usecase.ObserveLegalDocument
import com.quare.bibleplanner.core.legal.domain.usecase.PrefetchLegalDocuments
import com.quare.bibleplanner.core.legal.domain.usecase.RefreshLegalDocument
import com.quare.bibleplanner.core.legal.domain.usecase.impl.ObserveLegalDocumentUseCase
import com.quare.bibleplanner.core.legal.domain.usecase.impl.PrefetchLegalDocumentsUseCase
import com.quare.bibleplanner.core.legal.domain.usecase.impl.RefreshLegalDocumentUseCase
import com.quare.bibleplanner.core.utils.ioDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal const val LEGAL_TEXTS_DIRECTORY = "legal"

val legalModule = module {
    includes(platformLegalModule)
    factoryOf(::SiteLegalRemoteDataSource).bind<LegalRemoteDataSource>()
    // Why: one for the whole app, so the screen follows the text the launch's download saves.
    single<LegalLocalDataSource> {
        FileLegalLocalDataSource(
            directory = get(),
            dispatcher = ioDispatcher,
        )
    }
    factoryOf(::LegalDocumentParserImpl).bind<LegalDocumentParser>()
    factoryOf(::LegalLanguageMapper)
    // Why: one for the whole app, so its mutexes keep two callers from downloading the same text.
    single<LegalRepository> {
        LegalRepositoryImpl(
            local = get(),
            remote = get(),
            parser = get(),
            languageMapper = get(),
            currentTimestampProvider = get(),
            dispatcher = Dispatchers.Default,
        )
    }
    factoryOf(::ObserveLegalDocumentUseCase).bind<ObserveLegalDocument>()
    factoryOf(::RefreshLegalDocumentUseCase).bind<RefreshLegalDocument>()
    factoryOf(::PrefetchLegalDocumentsUseCase).bind<PrefetchLegalDocuments>()
}

// Why: the LegalTextDirectory of each platform.
internal expect val platformLegalModule: Module
