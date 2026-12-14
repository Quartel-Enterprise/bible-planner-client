package com.quare.bibleplanner.feature.read.presentation.listening.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel

// Why: the reader's state already combines five flows, so the session and whether the chapter holds the audio go as one.
internal data class ListeningPlaybackSnapshot(
    val state: ChapterListeningStateModel,
    val isChapterActive: Boolean,
)
