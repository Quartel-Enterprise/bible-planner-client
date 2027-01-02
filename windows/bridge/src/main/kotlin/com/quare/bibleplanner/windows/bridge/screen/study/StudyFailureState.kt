package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.serialization.Serializable

// Why: a study that failed. A null cause is a failure that has nothing to do with the connection.
@Serializable
internal data class StudyFailureState(
    val cause: ConnectionCause?,
)
