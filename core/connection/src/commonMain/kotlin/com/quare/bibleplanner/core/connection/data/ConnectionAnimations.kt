package com.quare.bibleplanner.core.connection.data

import bibleplanner.core.connection.generated.files.BundledFiles
import com.quare.bibleplanner.core.connection.domain.model.ConnectionIllustration

object ConnectionAnimations {
    // Why: the frame a still picture shows, for whoever turned motion off: every part of the drawing is in place.
    const val STILL_FRAME = 140

    fun readJson(
        illustration: ConnectionIllustration,
        isDark: Boolean,
    ): String {
        val theme = if (isDark) "dark" else "light"
        return BundledFiles.readBytes("animations/connection_${illustration.fileKey}_$theme.json").decodeToString()
    }
}
