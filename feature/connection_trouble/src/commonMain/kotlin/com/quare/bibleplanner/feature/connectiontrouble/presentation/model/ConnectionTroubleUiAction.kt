package com.quare.bibleplanner.feature.connectiontrouble.presentation.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

sealed interface ConnectionTroubleUiAction {
    // Why: each platform opens what its system lets apps open: a settings screen, the network's sign-in page or nothing.
    data class OpenFix(
        val cause: ConnectionFailureCause,
    ) : ConnectionTroubleUiAction
}
