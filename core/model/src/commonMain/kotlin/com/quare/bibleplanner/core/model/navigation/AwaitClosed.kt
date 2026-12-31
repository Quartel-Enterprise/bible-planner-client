package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: for what comes up after a sheet, which the person can close without its ViewModel knowing (a swipe, the back
 * gesture). False when the route never opened, or was closed before anyone waited for it.
 */
suspend fun AppBackStack.awaitClosed(route: NavKey): Boolean {
    val timeToOpen: Duration = 2.seconds
    withTimeoutOrNull(timeToOpen) { entries.first { routes -> route in routes } } ?: return false
    entries.first { routes -> route !in routes }
    return true
}
