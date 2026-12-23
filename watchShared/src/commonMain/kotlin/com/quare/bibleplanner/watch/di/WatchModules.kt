package com.quare.bibleplanner.watch.di

import com.quare.bibleplanner.core.books.di.booksModule
import com.quare.bibleplanner.core.chapterlistening.di.chapterListeningModule
import com.quare.bibleplanner.core.datastore.di.dataStoreProviderModule
import com.quare.bibleplanner.core.date.di.dateModule
import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.devices.di.devicesModule
import com.quare.bibleplanner.core.di.modelModule
import com.quare.bibleplanner.core.episodes.di.episodesModule
import com.quare.bibleplanner.core.network.data.di.networkModule
import com.quare.bibleplanner.core.plan.di.planModule
import com.quare.bibleplanner.core.provider.analytics.di.analyticsModule
import com.quare.bibleplanner.core.provider.appcheck.di.appCheckModule
import com.quare.bibleplanner.core.provider.crashlytics.di.crashlyticsModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.room.di.roomModule
import com.quare.bibleplanner.core.provider.supabase.supabaseModule
import com.quare.bibleplanner.core.remoteconfig.di.remoteConfigModule
import com.quare.bibleplanner.core.search.di.searchModule
import com.quare.bibleplanner.core.sync.di.syncModule
import com.quare.bibleplanner.core.user.di.userModule
import com.quare.bibleplanner.core.utils.di.utilsModule
import com.quare.bibleplanner.core.utils.jsonreader.di.jsonReaderModule
import com.quare.bibleplanner.core.watch.di.watchModule
import com.quare.bibleplanner.core.watchlink.di.watchLinkModule
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import software.quare.connectivity.connectivityModule

// Why: the shared player writes the book's name with it, and the rest of dayStudyModule is for the AI studies.
private val bookNameModule: Module = module {
    factoryOf(::BookIdWireNameMapper)
}

/*
 * Why: the watch's own list instead of CommonKoinUtils.modules, which brings the ads, the store billing and every
 * phone screen. A module enters here when a watch screen needs it.
 */
internal val watchModules: List<Module> = listOf(
    analyticsModule,
    appCheckModule,
    bookNameModule,
    booksModule,
    chapterListeningModule,
    connectivityModule,
    crashlyticsModule,
    dataStoreProviderModule,
    dateModule,
    devicesModule,
    episodesModule,
    jsonReaderModule,
    languageProviderModule,
    modelModule,
    networkModule,
    planModule,
    remoteConfigModule,
    roomModule,
    searchModule,
    supabaseModule,
    syncModule,
    userModule,
    utilsModule,
    watchAppModule,
    watchLinkModule,
    watchModule,
)
