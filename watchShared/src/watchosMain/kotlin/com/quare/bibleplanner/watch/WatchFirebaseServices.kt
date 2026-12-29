package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

// Why: what Swift makes once Firebase is configured, which takes the watch's own GoogleService-Info.plist.
class WatchFirebaseServices(
    val appCheckTokenProvider: AppCheckTokenProvider,
    val crashReporter: CrashReporter,
)
