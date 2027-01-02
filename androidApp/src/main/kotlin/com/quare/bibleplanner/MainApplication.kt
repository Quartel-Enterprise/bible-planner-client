package com.quare.bibleplanner

import android.app.Application
import androidx.work.Configuration
import com.quare.bibleplanner.core.episodes.domain.usecase.ResumeInterruptedEpisodeDownloads
import com.quare.bibleplanner.core.provider.appcheck.configureAppCheck
import com.quare.bibleplanner.core.provider.billing.configureRevenueCat
import com.quare.bibleplanner.core.provider.crashlytics.configure
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.utils.isDebuggable
import com.quare.bibleplanner.di.androidAppModule
import com.quare.bibleplanner.di.androidDevSignInModule
import com.quare.bibleplanner.di.androidPlatformModules
import com.quare.bibleplanner.di.initializeKoin
import com.quare.bibleplanner.storescreenshots.StoreVideo
import com.quare.bibleplanner.widget.KeepTodayWidgetCurrent
import org.koin.android.ext.koin.androidContext
import org.koin.mp.KoinPlatform

class MainApplication :
    Application(),
    Configuration.Provider {
    override val workManagerConfiguration: Configuration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        // Why: RevenueCat is configured before Koin starts, so this can't inject IsDebugBuild.
        val isDebug = isDebuggable()
        configureRevenueCat(isDebug = isDebug)
        configureAppCheck(
            isDebug = isDebug,
            debugToken = getString(R.string.app_check_debug_token),
        )

        val context = this@MainApplication
        initializeKoin(
            config = {
                androidContext(context)
            },
            // Why: the store video's sample reading, in the one debug build that carries it (docs/store-video.md).
            platformModules = androidPlatformModules + androidAppModule + androidDevSignInModule +
                StoreVideo.createModules(context),
        )
        KoinPlatform.getKoin().get<CrashReporter>().configure(isDebug = isDebug)
        // Why: an episode download Android ended with the app goes on from the bytes it kept.
        KoinPlatform.getKoin().get<ResumeInterruptedEpisodeDownloads>().invoke()
        KoinPlatform.getKoin().get<KeepTodayWidgetCurrent>().start()
        StoreVideo.seedOrOpen()
    }
}
