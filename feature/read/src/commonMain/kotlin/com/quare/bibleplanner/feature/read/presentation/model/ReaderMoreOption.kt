package com.quare.bibleplanner.feature.read.presentation.model

enum class ReaderMoreOption {
    // Why: only where the bar has no button for it, a phone held upright.
    APPEARANCE,
    ANNOTATIONS,
    BIBLE_VERSIONS,
    VERTICAL_READING,
    READING_RULER,
    ;

    val key: String
        get() = name.lowercase()
}
