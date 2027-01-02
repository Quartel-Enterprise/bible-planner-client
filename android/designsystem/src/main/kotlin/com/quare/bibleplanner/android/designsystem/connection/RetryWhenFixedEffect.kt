package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/*
 * Why: the failure says the app tries again by itself. The network coming back is heard, and a clock set right only
 * shows when the person returns from the settings.
 */
@Composable
internal fun RetryWhenFixedEffect(
    cause: ConnectionFailureCause,
    onRetry: () -> Unit,
) {
    val latestOnRetry by rememberUpdatedState(onRetry)
    val actions = LocalConnectionActions.current
    if (cause == ConnectionFailureCause.WRONG_CLOCK) {
        var hasLeft by remember { mutableStateOf(false) }
        LifecycleResumeEffect(Unit) {
            if (hasLeft) latestOnRetry()
            onPauseOrDispose { hasLeft = true }
        }
    }
    LaunchedEffect(actions, cause) {
        actions ?: return@LaunchedEffect
        val isWorking = if (cause.isNetworkMissing()) actions.isOnline else actions.hasTrouble.map { !it }
        isWorking.dropWhile { it }.first { it }
        latestOnRetry()
    }
}

private fun ConnectionFailureCause.isNetworkMissing(): Boolean =
    this == ConnectionFailureCause.OFFLINE || this == ConnectionFailureCause.CAPTIVE_PORTAL
