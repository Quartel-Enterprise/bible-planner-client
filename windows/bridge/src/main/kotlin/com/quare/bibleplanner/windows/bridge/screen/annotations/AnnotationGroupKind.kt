package com.quare.bibleplanner.windows.bridge.screen.annotations

import kotlinx.serialization.Serializable

@Serializable
internal enum class AnnotationGroupKind {
    Today,
    Yesterday,
    Month,
}
