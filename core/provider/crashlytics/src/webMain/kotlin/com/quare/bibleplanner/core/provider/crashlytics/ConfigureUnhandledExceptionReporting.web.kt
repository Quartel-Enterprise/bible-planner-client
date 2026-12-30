package com.quare.bibleplanner.core.provider.crashlytics

// Why: the page's Crashlytics SDK listens to the window's error events, where an uncaught coroutine exception ends up.
internal actual fun configureUnhandledExceptionReporting() {}
