package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel

sealed interface WatchReaderContent {
    data object Downloading : WatchReaderContent

    data object NoConnection : WatchReaderContent

    data object Failed : WatchReaderContent

    data class Verses(
        val verses: List<WatchVerseModel>,
    ) : WatchReaderContent
}
