package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

// Why: the studies being generated, or ready, while their page isn't the one in view.
@Serializable
internal data class BackgroundStudiesState(
    val studies: List<BackgroundStudyState>,
)
