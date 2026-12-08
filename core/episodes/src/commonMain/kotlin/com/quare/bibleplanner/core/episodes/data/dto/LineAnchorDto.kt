package com.quare.bibleplanner.core.episodes.data.dto

// Why: [at] is the fraction of the line's duration, from its start.
internal data class LineAnchorDto(
    val line: Int,
    val at: Double,
) : AnchorDto
