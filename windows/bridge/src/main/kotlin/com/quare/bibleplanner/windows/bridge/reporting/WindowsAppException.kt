package com.quare.bibleplanner.windows.bridge.reporting

import com.quare.bibleplanner.windows.bridge.protocol.AppFailureFrame
import com.quare.bibleplanner.windows.bridge.protocol.BridgeRequest

/*
 * Why: a failure of the C# app, with its own stack in place of this one's. Sentry groups the reports by their stack, so
 * with this one's every failure of the app would be the same.
 */
internal class WindowsAppException(
    failure: BridgeRequest.AppFailure,
) : RuntimeException("${failure.name}: ${failure.message}") {
    init {
        stackTrace = failure.frames.map(::toStackTraceElement).toTypedArray()
    }

    // Why: Kotlin can't name the parameters of a Java constructor: the class, the method, its file and its line.
    @Suppress("ktlint:quare:named-arguments-required")
    private fun toStackTraceElement(frame: AppFailureFrame): StackTraceElement = StackTraceElement(
        frame.type,
        frame.method,
        null,
        frame.line ?: UNKNOWN_LINE,
    )

    private companion object {
        const val UNKNOWN_LINE = -1
    }
}
