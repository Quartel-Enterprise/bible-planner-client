package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.connection.domain.usecase.IsBehindCaptivePortal
import com.quare.bibleplanner.windows.bridge.network.WindowsIsBehindCaptivePortal
import io.ktor.client.HttpClient
import org.koin.dsl.module
import kotlin.time.TimeSource

// Why: only Android and Windows tell a network that wants a sign-in; the shared module says false on the JVM.
internal val windowsConnectionModule = module {
    single<IsBehindCaptivePortal> { WindowsIsBehindCaptivePortal(timeSource = TimeSource.Monotonic) { HttpClient() } }
}
