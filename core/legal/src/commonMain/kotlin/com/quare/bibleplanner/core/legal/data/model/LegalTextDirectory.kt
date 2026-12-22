package com.quare.bibleplanner.core.legal.data.model

import kotlinx.io.files.Path

// Why: null where the platform has no file system to keep the texts in (the browser).
internal data class LegalTextDirectory(
    val path: Path?,
)
