package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.windows.bridge.screen.reader.ChapterLinkState
import kotlinx.serialization.Serializable

/*
 * Why: progress goes from 0 to 1, and the times are the texts every UI shows. The offsets of word are of the text of
 * versionId, which may not be the version the reader shows. day is null outside of today's reading, and lockedChapter
 * the one that has to be unlocked to go on.
 */
@Serializable
internal data class ListeningSessionState(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumber: Int?,
    val verseText: String?,
    val word: ListeningWordState?,
    val verseIndex: Int,
    val verseCount: Int,
    val status: ListeningStatusModel,
    val progress: Float,
    val elapsed: String,
    val remaining: String,
    val total: String,
    val versionId: String,
    val version: String,
    val day: ListeningDayState?,
    val lockedChapter: ChapterLinkState?,
)
