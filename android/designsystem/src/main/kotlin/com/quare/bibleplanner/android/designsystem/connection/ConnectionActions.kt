package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed

// Why: any screen's failure opens the page about the connection and hears it come back, so the root gives both.
class ConnectionActions(
    val observeFixed: ObserveConnectionFixed,
    val openTrouble: (ConnectionFailureCause) -> Unit,
) {
    private var shownFailures by mutableIntStateOf(0)

    // Why: a screen telling the failure makes the root's notice say the same twice.
    val isFailureShown: Boolean
        get() = shownFailures > 0

    internal fun onFailureShown() {
        shownFailures++
    }

    internal fun onFailureHidden() {
        shownFailures--
    }
}
