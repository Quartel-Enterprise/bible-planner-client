package com.quare.bibleplanner.windows.bridge

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.AppViewModel
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.language.di.jvmLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.measurementprotocol.MeasurementProtocolAnalyticsService
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.di.initializeInProcessKoin
import com.quare.bibleplanner.feature.applanguage.di.jvmAppLanguageModule
import com.quare.bibleplanner.feature.applanguage.presentation.initAppLocale
import com.quare.bibleplanner.feature.login.di.jvmLoginModule
import com.quare.bibleplanner.windows.bridge.appcheck.readAppCheckDebugConfigOrNull
import com.quare.bibleplanner.windows.bridge.connection.BridgeConnection
import com.quare.bibleplanner.windows.bridge.devsignin.readDevSignInSecretOrNull
import com.quare.bibleplanner.windows.bridge.di.createScreenFactories
import com.quare.bibleplanner.windows.bridge.di.createWindowsAppCheckModule
import com.quare.bibleplanner.windows.bridge.di.createWindowsBillingModule
import com.quare.bibleplanner.windows.bridge.di.createWindowsDevSignInModule
import com.quare.bibleplanner.windows.bridge.di.createWindowsReportingModule
import com.quare.bibleplanner.windows.bridge.di.windowsAudioModule
import com.quare.bibleplanner.windows.bridge.di.windowsConnectionModule
import com.quare.bibleplanner.windows.bridge.di.windowsDownloadsModule
import com.quare.bibleplanner.windows.bridge.di.windowsEpisodesModule
import com.quare.bibleplanner.windows.bridge.di.windowsReaderModule
import com.quare.bibleplanner.windows.bridge.di.windowsRemindersModule
import com.quare.bibleplanner.windows.bridge.di.windowsStoreModule
import com.quare.bibleplanner.windows.bridge.network.trustWindowsCertificates
import com.quare.bibleplanner.windows.bridge.protocol.BridgeMessage
import com.quare.bibleplanner.windows.bridge.reporting.BridgeStoppedException
import com.quare.bibleplanner.windows.bridge.reporting.WindowsAppException
import com.quare.bibleplanner.windows.bridge.samplereading.createSampleReadingOrNull
import com.quare.bibleplanner.windows.bridge.session.BridgeSession
import com.quare.bibleplanner.windows.bridge.session.ClosingSaves
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import org.koin.core.context.GlobalContext
import java.io.FileDescriptor
import java.io.FileOutputStream
import kotlin.system.exitProcess
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val lastSavesDelay: Duration = 1.seconds
private val readMarksTimeout: Duration = 15.seconds
private val closingSavesTimeout: Duration = 15.seconds
private val lastEventsTimeout: Duration = 2.seconds
private const val TEST_ACCOUNT_VARIABLE = "BIBLE_PLANNER_TEST_ACCOUNT"

fun main() {
    trustWindowsCertificates()
    // Why: a failure must end the process too, or the threads the app started would keep it alive after the window.
    val exitCode = try {
        runBridge()
        0
    } catch (error: Throwable) {
        Logger.e(BridgeStoppedException(error)) { "The bridge stopped after a failure" }
        1
    }
    exitProcess(exitCode)
}

private fun runBridge() {
    val isDevelopment = System.getProperty("bibleplanner.debug").toBoolean()
    // Why: stdout carries only the bridge's messages; the app's own logging would corrupt them.
    val output = FileOutputStream(FileDescriptor.out).bufferedWriter()
    System.setOut(System.err)
    val sampleReading = createSampleReadingOrNull()
    initializeInProcessKoin(
        platformModules = listOf(
            jvmAppLanguageModule,
            jvmLanguageProviderModule,
            jvmLoginModule,
            languageProviderModule,
            createWindowsAppCheckModule(
                debugConfig = readAppCheckDebugConfigOrNull(System.getProperty("bibleplanner.appCheckDebug")),
                isDevelopment = isDevelopment,
            ),
            createWindowsBillingModule(isDevelopment),
            createWindowsDevSignInModule(
                secret = readDevSignInSecretOrNull(System.getProperty("bibleplanner.devSignIn")),
            ),
            windowsAudioModule,
            windowsConnectionModule,
            windowsEpisodesModule,
            windowsReaderModule,
            windowsRemindersModule,
            windowsStoreModule,
            createWindowsReportingModule(isDevelopment),
        ),
        databaseBuilder = ::getDatabaseBuilder,
        isDebug = isDevelopment,
        downloadNotifierModule = windowsDownloadsModule,
        overrideModules = sampleReading?.modules.orEmpty(),
    )
    val koin = GlobalContext.get()
    val json = Json
    val connection = BridgeConnection(
        input = System.`in`.bufferedReader(),
        output = output,
        json = json,
        ioDispatcher = Dispatchers.IO,
    )
    runBlocking(Dispatchers.Main) {
        sampleReading?.seed(koin)
        initAppLocale(
            getAppLanguageFlow = koin.get(),
            applyLocale = koin.get(),
        )
        val appHolder = ViewModelHolder(AppViewModel::class) { koin.get() }
        /*
         * Why: an automated run names the test account to start signed in to, as BIBLE_PLANNER_TEST_AREA names its
         * window's area. Read first, so a start without it, as every start of an installed app is, builds nothing of
         * the sign-in.
         */
        System.getenv(TEST_ACCOUNT_VARIABLE)?.let { accountName ->
            koin.get<SignInToTestAccountAtLaunch>()(accountName)
        }
        val closingSaves = ClosingSaves(koin.get<ApplicationScope>())
        val session = BridgeSession(
            screenFactories = createScreenFactories(
                koin = koin,
                json = json,
            ),
            closingSaves = closingSaves,
            onForegroundChange = { isForeground ->
                if (isForeground) {
                    appHolder.viewModel.onAppForegrounded()
                } else {
                    appHolder.viewModel.onAppBackgrounded()
                }
            },
            onReturn = { koin.get<AppForegroundStateHolder>().onReturned() },
            onAppFailure = { failure -> koin.get<CrashReporter>().recordException(WindowsAppException(failure)) },
            emit = connection::emit,
        )
        connection.emit(BridgeMessage.Ready)
        connection.run(session::handle)
        /*
         * Why: a screen shows a change before it is saved, so a day marked right before the window closes would be lost
         * if the process ended now. A read mark holds the lock until it is saved, however slow the disk is; the delay
         * covers the other, single write saves. The window is already gone, so nobody waits for this.
         */
        delay(lastSavesDelay)
        withTimeoutOrNull(readMarksTimeout) { koin.get<ReadStatusUpdateLock>().mutex.withLock {} }
        session.closeAll()
        withTimeoutOrNull(closingSavesTimeout) { closingSaves.joinAll() }
        appHolder.clear()
        withTimeoutOrNull(lastEventsTimeout) {
            (koin.get<AnalyticsService>() as? MeasurementProtocolAnalyticsService)?.finish()
        }
    }
}
