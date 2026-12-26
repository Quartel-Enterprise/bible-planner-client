package com.quare.bibleplanner.windows.bridge.screen.books

// Why: Unavailable asks for a Bible version to be downloaded; Hidden is a verse a downloaded version has no text of.
internal enum class PassageTextStatus {
    WholeChapter,
    Loading,
    Unavailable,
    Hidden,
    Loaded,
}
