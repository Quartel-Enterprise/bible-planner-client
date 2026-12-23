package com.quare.bibleplanner.core.provider.crashlytics

// Why: the watch app links no Crashlytics, whose symbols the reporting of the iOS and Mac apps needs.
internal actual fun configureUnhandledExceptionReporting() {}
