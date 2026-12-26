package com.quare.bibleplanner.windows.bridge

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.AppViewModel
import com.quare.bibleplanner.core.plan.domain.ReadStatusUpdateLock
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.provider.language.di.jvmLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.di.initializeInProcessKoin
import com.quare.bibleplanner.feature.applanguage.di.jvmAppLanguageModule
import com.quare.bibleplanner.feature.applanguage.presentation.initAppLocale
import com.quare.bibleplanner.feature.login.di.jvmLoginModule
import com.quare.bibleplanner.windows.bridge.connection.BridgeConnection
import com.quare.bibleplanner.windows.bridge.di.createScreenFactories
import com.quare.bibleplanner.windows.bridge.protocol.BridgeMessage
import com.quare.bibleplanner.windows.bridge.session.BridgeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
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

fun main() {
    // Why: a failure must end the process too, or the threads the app started would keep it alive after the window.
    val exitCode = try {
        runBridge()
        0
    } catch (error: Throwable) {
        Logger.e(error) { "The bridge stopped after a failure" }
        1
    }
    exitProcess(exitCode)
}

private fun runBridge() {
    // Why: stdout carries only the bridge's messages; the app's own logging would corrupt them.
    val output = FileOutputStream(FileDescriptor.out).bufferedWriter()
    System.setOut(System.err)
    initializeInProcessKoin(
        platformModules = listOf(
            jvmAppLanguageModule,
            jvmLanguageProviderModule,
            jvmLoginModule,
            languageProviderModule,
        ),
        databaseBuilder = ::getDatabaseBuilder,
        isDebug = System.getProperty("bibleplanner.debug").toBoolean(),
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
        initAppLocale(
            getAppLanguageFlow = koin.get(),
            applyLocale = koin.get(),
        )
        val appHolder = ViewModelHolder(AppViewModel::class) { koin.get() }
        val session = BridgeSession(
            screenFactories = createScreenFactories(
                koin = koin,
                json = json,
            ),
            onForegroundChange = { isForeground ->
                if (isForeground) {
                    appHolder.viewModel.onAppForegrounded()
                } else {
                    appHolder.viewModel.onAppBackgrounded()
                }
            },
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
        // Why: a closing screen saves what it still holds, such as a note being typed, in the application scope.
        val applicationJob = koin.get<ApplicationScope>().coroutineContext.job
        val earlierJobs = applicationJob.children.toSet()
        session.closeAll()
        withTimeoutOrNull(closingSavesTimeout) { (applicationJob.children.toSet() - earlierJobs).joinAll() }
        appHolder.clear()
    }
}
