package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.windows.bridge.screen.reader.ChapterLinkState
import kotlinx.serialization.Serializable

/*
 * Why: finishedChapter is one heard to its end and not marked as read yet, which the reader offers to do, and
 * playingChapter the one already playing after it.
 */
@Serializable
internal data class ReaderListeningState(
    val isAvailable: Boolean,
    val session: ListeningSessionState?,
    val finishedChapter: ChapterLinkState?,
    val playingChapter: ChapterLinkState?,
)
