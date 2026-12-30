package com.quare.bibleplanner.core.provider.crashlytics

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

/*
 * Why: the web's Crashlytics SDK lives in the React page, which hands the shared library a function that records an
 * error. That SDK has no switch for collection, so the gate the other platforms get from Firebase is kept here.
 */
class CallbackCrashReporter(
    private val recordError: (Throwable) -> Unit,
) : CrashReporter {
    private var isCollectionEnabled = false

    override fun setCollectionEnabled(enabled: Boolean) {
        isCollectionEnabled = enabled
    }

    override fun recordException(throwable: Throwable) {
        if (isCollectionEnabled) recordError(throwable)
    }
}
