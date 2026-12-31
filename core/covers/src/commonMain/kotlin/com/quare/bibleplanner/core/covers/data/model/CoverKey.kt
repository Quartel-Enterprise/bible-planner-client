package com.quare.bibleplanner.core.covers.data.model

import com.quare.bibleplanner.core.covers.domain.model.CoverKind

internal data class CoverKey(
    val kind: CoverKind,
    val book: String,
)
