package com.quare.bibleplanner.reminder

import android.content.BroadcastReceiver
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Why: Android may end the process as soon as onReceive returns; goAsync keeps it for the few seconds the work takes.
internal fun BroadcastReceiver.launchAsync(work: suspend () -> Unit) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            suspendRunCatching { work() }.onFailure { error -> Logger.e(error) { "Failed to handle a broadcast" } }
        } finally {
            pendingResult.finish()
        }
    }
}
