package com.quare.bibleplanner.android.designsystem.action

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

internal fun Context.startFirstAvailableActivity(vararg intents: Intent) {
    for (intent in intents) {
        try {
            startActivity(intent)
            return
        } catch (_: ActivityNotFoundException) {
            continue
        } catch (_: SecurityException) {
            continue
        }
    }
}
