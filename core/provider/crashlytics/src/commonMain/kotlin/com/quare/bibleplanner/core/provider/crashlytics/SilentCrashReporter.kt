package com.quare.bibleplanner.core.provider.crashlytics

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

/*
 * Why: the web and the JVM (tests, tools and the Windows app run from a checkout) report nothing, and the Mac and watch
 * apps only configure Firebase when their build has a GoogleService-Info.plist, so their reports go nowhere otherwise.
 */
object SilentCrashReporter : CrashReporter {
    override fun setCollectionEnabled(enabled: Boolean) {}

    override fun recordException(throwable: Throwable) {}
}
