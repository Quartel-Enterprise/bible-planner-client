package com.quare.bibleplanner.feature.connectiontrouble.presentation.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

// Why: the cause to tell, or null while the root shows no notice.
data class ConnectionNoticeUiState(
    val cause: ConnectionFailureCause?,
    // Why: the session ended without the person asking, which comes before any news about the server.
    val isSessionLost: Boolean,
)
