package com.quare.bibleplanner.windows.bridge.reporting

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import io.sentry.Sentry
import io.sentry.SentryEvent
import io.sentry.SentryOptions
import java.util.concurrent.atomic.AtomicBoolean

// Why: Crashlytics has no SDK for Windows and takes no report by any other way.
internal class SentryCrashReporter(
    private val config: ReportingConfig,
    private val hideHomeFolder: HideHomeFolder,
) : CrashReporter {
    private val hasReportedCertificate = AtomicBoolean(false)

    override fun setCollectionEnabled(enabled: Boolean) {
        if (enabled) start() else Sentry.close()
    }

    override fun recordException(throwable: Throwable) {
        /*
         * Why: the shared code logs each request that fails as an error, which offline would bury the real ones. A
         * certificate Java doesn't trust fails them all, and is worth knowing once.
         */
        val isLeftOut = if (throwable.isCertificateFailure()) {
            hasReportedCertificate.getAndSet(true)
        } else {
            throwable.isNetworkFailure()
        }
        if (isLeftOut) return
        Sentry.captureException(throwable)
    }

    private fun start() {
        if (config.sentryDsn.isBlank()) return
        Sentry.init { options ->
            options.dsn = config.sentryDsn
            options.release = "$RELEASE_PACKAGE@${config.appVersion}"
            options.setTag("platform", "windows")
            // Why: the computer's name is often its owner's.
            options.isAttachServerName = false
            options.addInAppInclude("com.quare")
            options.addInAppInclude("BiblePlanner")
            options.beforeSend = SentryOptions.BeforeSendCallback { event, _ ->
                hideHomeFolderIn(event)
                event
            }
        }
    }

    private fun hideHomeFolderIn(event: SentryEvent) {
        event.exceptions?.forEach { exception -> exception.value = exception.value?.let(hideHomeFolder::invoke) }
    }

    private companion object {
        const val RELEASE_PACKAGE = "com.quare.bibleplanner"
    }
}
