package com.quare.bibleplanner.core.covers.domain.model

/*
 * Why: the Lottie files a screen draws on top of each other: the grey one whole, and the colored one over it, cut from
 * the bottom at the share of the book already read. A series' cover has no grey one. Their markers name the segments:
 * "loop", and for a book also "finale" and "finished".
 */
data class CoverAnimation(
    val coloredJson: String,
    val greyJson: String?,
)
