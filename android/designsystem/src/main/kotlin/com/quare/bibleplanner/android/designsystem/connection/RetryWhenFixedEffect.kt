package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

/*
 * Why: the failure says the app tries again by itself, when the connection is heard coming back and when the person
 * returns from where it is fixed. Only while the screen is seen: nobody waits for a retry in the background.
 */
@Composable
fun RetryWhenFixedEffect(
    cause: ConnectionFailureCause,
    isRetryCostly: Boolean,
    onRetry: () -> Unit,
) {
    val latestOnRetry by rememberUpdatedState(onRetry)
    val actions = LocalConnectionActions.current
    if (cause.fixLabelResOrNull != null) ReturnFromFixEffect(onReturn = { latestOnRetry() })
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
