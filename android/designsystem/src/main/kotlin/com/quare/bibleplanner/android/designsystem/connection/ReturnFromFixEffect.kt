package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect

// Why: what the person changed in the settings or in the network's sign-in page shows once they are back.
@Composable
fun ReturnFromFixEffect(onReturn: () -> Unit) {
    val latestOnReturn by rememberUpdatedState(onReturn)
    var hasLeft by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (hasLeft) latestOnReturn()
        onPauseOrDispose { hasLeft = true }
    }
}
