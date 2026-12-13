@file:JsExport

package com.quare.bibleplanner.bridge

/*
 * Why: :core:presentation's Watch is a fun interface in commonMain, which isn't exported to JavaScript. React stops
 * observing through this instead.
 */
class JsWatch internal constructor(
    private val onCancel: () -> Unit,
) {
    fun cancel() {
        onCancel()
    }
}
