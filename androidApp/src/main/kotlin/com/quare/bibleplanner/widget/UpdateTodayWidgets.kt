package com.quare.bibleplanner.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.suspendRunCatching

/*
 * Why: a drawing that fails is no reason to crash the app or to stop asking for the next ones. Glance draws through
 * WorkManager, which some modified systems can't start: they lack a method of the Android version they report, and that
 * is an error and not an exception (see the startup provider in the manifest).
 */
internal suspend fun Context.updateTodayWidgets() {
    try {
        suspendRunCatching { TodayWidget().updateAll(this) }
            .onFailure { throwable -> Logger.e(throwable) { "Failed to draw the widget" } }
    } catch (error: LinkageError) {
        Logger.e(error) { "This device can't draw the widget" }
    }
}
