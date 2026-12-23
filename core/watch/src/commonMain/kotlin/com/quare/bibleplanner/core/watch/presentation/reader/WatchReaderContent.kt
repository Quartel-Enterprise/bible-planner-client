package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel

sealed interface WatchReaderContent {
    sealed interface Missing : WatchReaderContent

    data object Downloading : Missing

    data object NoConnection : Missing

    data object Failed : Missing

    data class Verses(
        val verses: List<WatchVerseModel>,
    ) : WatchReaderContent
}
