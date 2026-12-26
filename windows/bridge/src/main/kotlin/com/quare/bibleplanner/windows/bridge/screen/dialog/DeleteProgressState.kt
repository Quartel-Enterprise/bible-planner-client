package com.quare.bibleplanner.windows.bridge.screen.dialog

import kotlinx.serialization.Serializable

// Why: isSignedIn picks the text of the question, so it is null once the question was answered.
@Serializable
internal data class DeleteProgressState(
    val status: DeleteProgressStatus,
    val isSignedIn: Boolean?,
)
