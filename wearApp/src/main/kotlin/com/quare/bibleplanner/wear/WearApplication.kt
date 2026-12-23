package com.quare.bibleplanner.wear

import android.app.Application
import com.quare.bibleplanner.core.provider.appcheck.configureAppCheck
import com.quare.bibleplanner.core.provider.crashlytics.configure
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.utils.isDebuggable
import com.quare.bibleplanner.wear.di.wearModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class WearApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val isDebug = isDebuggable()
        configureAppCheck(
            isDebug = isDebug,
            debugToken = getString(R.string.app_check_debug_token),
        )
        val koin = startKoin {
            androidContext(this@WearApplication)
            modules(wearModules)
        }.koin
        koin.get<CrashReporter>().configure(isDebug = isDebug)
    }
}
