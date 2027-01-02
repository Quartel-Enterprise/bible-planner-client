package com.quare.bibleplanner.feature.connectiontrouble.presentation.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

// Why: the cause to tell, or null while the root shows no notice.
data class ConnectionNoticeUiState(
    val cause: ConnectionFailureCause?,
)
