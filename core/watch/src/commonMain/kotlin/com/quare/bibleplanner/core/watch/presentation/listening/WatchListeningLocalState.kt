package com.quare.bibleplanner.core.watch.presentation.listening

internal data class WatchListeningLocalState(
    val request: WatchListeningRequest,
    val refusedNext: WatchRefusedNextChapterModel?,
)
