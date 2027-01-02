package com.quare.bibleplanner.feature.connectiontrouble.presentation.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

// Why: a null cause is a trouble that ended while the page was open, which then says everything works again.
data class ConnectionTroubleUiState(
    val cause: ConnectionFailureCause?,
    val isSignedIn: Boolean,
    val lastAttemptAtMillis: Long?,
    val isRetrying: Boolean,
)
