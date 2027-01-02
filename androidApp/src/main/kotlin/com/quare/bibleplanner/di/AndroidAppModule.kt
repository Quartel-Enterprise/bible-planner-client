package com.quare.bibleplanner.di

import com.quare.bibleplanner.NativeAppRoot
import com.quare.bibleplanner.R
import com.quare.bibleplanner.android.designsystem.cover.CoverCompositionStore
import com.quare.bibleplanner.android.navigation.RequiredNativeEntryProvider
import com.quare.bibleplanner.android.navigation.loadNativeEntryFactories
import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.AlarmReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderAlarm
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderNotifier
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.watchlink.di.pairedWatchModule
import com.quare.bibleplanner.core.watchlink.domain.WatchConnectedNotifier
import com.quare.bibleplanner.nativeui.AndroidAppRoot
import com.quare.bibleplanner.nativeui.AndroidNativeEntryProvider
import com.quare.bibleplanner.notification.AndroidNotificationStringProvider
import com.quare.bibleplanner.notification.NotificationStringProvider
import com.quare.bibleplanner.reminder.AndroidReadingReminderAlarm
import com.quare.bibleplanner.reminder.AndroidReadingReminderNotifier
import com.quare.bibleplanner.watch.AndroidWatchConnectedNotifier
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

private const val COVER_PARSERS = 2

// Why: what the app binds on top of :shared's graph, the native root above all; the end-to-end flows bind it too.
internal val androidAppModule: Module = module {
    singleOf(::AndroidNotificationStringProvider).bind<NotificationStringProvider>()
    singleOf(::AndroidWatchConnectedNotifier).bind<WatchConnectedNotifier>()
    includes(pairedWatchModule)
    includes(todayWidgetModule)
    singleOf(::AndroidReadingReminderAlarm).bind<ReadingReminderAlarm>()
    singleOf(::AndroidReadingReminderNotifier).bind<ReadingReminderNotifier>()
    single {
        AlarmReadingReminderScheduler(
            repository = get(),
            getTodayReadingReminder = get(),
            alarm = get(),
            notifier = get(),
            timeZoneProvider = get(),
            clock = Clock.System,
        )
    }.bind<ReadingReminderScheduler>()
    single {
        CoverCompositionStore(
            observeCover = get(),
            // Why: a scroll brings several covers at once, and parsing them on every core would take the screen's frames.
            dispatcher = Dispatchers.Default.limitedParallelism(COVER_PARSERS),
        )
    }
    single<RequiredNativeEntryProvider> { AndroidNativeEntryProvider(loadNativeEntryFactories()) }
    single<NativeAppRoot> { AndroidAppRoot(nativeEntries = get()) }
}

/*
 * Why: the secret is a string resource only the debug build type fills, so a shipped build offers no test account.
 * Apart from the module above, which the end-to-end flows bind too: they sign in to no real backend.
 */
internal val androidDevSignInModule: Module = module {
    factory<DevSignInSecretProvider> {
        val context = androidContext()
        DevSignInSecretProvider { context.getString(R.string.dev_sign_in_secret) }
    }
}
