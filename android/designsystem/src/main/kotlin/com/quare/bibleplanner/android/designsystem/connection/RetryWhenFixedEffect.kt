package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

/*
 * Why: the failure says the app tries again by itself. The connection coming back is heard, and a clock set right
 * also shows at once when the person returns from the settings.
 */
@Composable
fun RetryWhenFixedEffect(
    cause: ConnectionFailureCause,
    isRetryCostly: Boolean,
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
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(actions, cause, isRetryCostly, lifecycle) {
        actions ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            actions
                .observeFixed(
                    cause = cause,
                    isRetryCostly = isRetryCostly,
                ).collect { latestOnRetry() }
        }
    }
}
