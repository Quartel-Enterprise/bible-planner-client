package com.quare.bibleplanner.tools.agentcli.di

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.appcheck.di.createDebugTokenAppCheckModule
import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckDebugConfig
import com.quare.bibleplanner.core.provider.language.di.jvmLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.feature.applanguage.di.jvmAppLanguageModule
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloader
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloaderFacade
import com.quare.bibleplanner.feature.login.di.jvmLoginModule
import com.quare.bibleplanner.tools.agentcli.log.SessionLog
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

private const val DEV_SIGN_IN_SECRET_VARIABLE = "DEV_SIGN_IN_SECRET"
private const val APP_CHECK_APP_ID_VARIABLE = "APP_CHECK_WINDOWS_APP_ID"
private const val APP_CHECK_API_KEY_VARIABLE = "APP_CHECK_WINDOWS_API_KEY"
private const val APP_CHECK_DEBUG_TOKEN_VARIABLE = "APP_CHECK_DEBUG_TOKEN"

// Why: the JVM modules no shared module includes, with in-process stand-ins for notifications and analytics.
fun createAgentCliModules(
    log: SessionLog,
    readVariable: (name: String) -> String?,
): List<Module> = listOfNotNull(
    jvmAppLanguageModule,
    jvmLanguageProviderModule,
    jvmLoginModule,
    languageProviderModule,
    module {
        single { getDatabaseBuilder() }
        single<BibleVersionDownloadNotifier> { LoggingBibleVersionDownloadNotifier(log) }
        singleOf(::InProcessBibleVersionDownloader)
        singleOf(::InProcessBibleVersionDownloaderFacade).bind<BibleVersionDownloaderFacade>()
        single<AnalyticsService> { RecordingAnalyticsService(log) }
        // Why: read when it runs, from what scripts/agent-cli.sh takes from local.properties, so no build holds it.
        factory<DevSignInSecretProvider> {
            DevSignInSecretProvider { readVariable(DEV_SIGN_IN_SECRET_VARIABLE).orEmpty() }
        }
    },
    /*
     * Why: the functions that require App Check (the episodes) refuse a call without a token, and Firebase has no SDK
     * for the JVM. So the CLI proves itself as the Windows app's development build does, with the same three values,
     * which scripts/agent-cli.sh takes from local.properties. Without one of them it sends no token, as before.
     */
    AppCheckDebugConfig
        .ofOrNull(
            appId = readVariable(APP_CHECK_APP_ID_VARIABLE),
            apiKey = readVariable(APP_CHECK_API_KEY_VARIABLE),
            debugToken = readVariable(APP_CHECK_DEBUG_TOKEN_VARIABLE),
        )?.let(::createDebugTokenAppCheckModule),
)
