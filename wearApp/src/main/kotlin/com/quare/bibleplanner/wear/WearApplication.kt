package com.quare.bibleplanner.wear

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import com.quare.bibleplanner.core.provider.appcheck.configureAppCheck
import com.quare.bibleplanner.core.provider.crashlytics.configure
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.utils.isDebuggable
import com.quare.bibleplanner.core.watch.domain.startup.InitializeWatchContent
import com.quare.bibleplanner.wear.di.wearModules
import com.quare.bibleplanner.wear.glance.RefreshWearGlances
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class WearApplication :
    Application(),
    SingletonImageLoader.Factory {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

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
        koin.get<InitializeWatchContent>()(applicationScope)
        applicationScope.launch { koin.get<RefreshWearGlances>()() }
    }

    // Why: by default the pictures could take 2% of the watch's storage; this keeps over a hundred of them.
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader
        .Builder(context)
        .diskCache {
            DiskCache
                .Builder()
                .directory(cacheDir.resolve(COVERS_DIRECTORY))
                .maxSizeBytes(COVERS_MAX_BYTES)
                .build()
        }.build()

    private companion object {
        const val COVERS_DIRECTORY = "covers"
        const val COVERS_MAX_BYTES = 10L * 1024 * 1024
    }
}
