package com.quare.bibleplanner.windows.bridge.screen.cover

import kotlinx.serialization.Serializable

// Why: the two Lottie files as text, both null while there is no cover. A series' cover has no grey one.
@Serializable
internal data class CoverState(
    val colored: String?,
    val grey: String?,
)
