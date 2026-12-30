package com.quare.bibleplanner.core.provider.crashlytics

/*
 * Why: the page's Crashlytics SDK listens to the window's error events. An uncaught coroutine exception gets there
 * too: on JS, kotlinx.coroutines hands it to the page's reportError, which dispatches that event.
 */
internal actual fun configureUnhandledExceptionReporting() {}
