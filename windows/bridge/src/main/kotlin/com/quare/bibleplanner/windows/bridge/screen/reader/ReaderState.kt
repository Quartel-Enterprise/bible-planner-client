package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

/*
 * Why: bookId and chapterNumber are the route's chapter, which the previous and next ones are around; vertical reading
 * adds others to chapters. versionAbbreviation is null while the selected version loads, and missingChapter is set with
 * the ChapterMissing content.
 */
@Serializable
internal data class ReaderState(
    val bookId: String,
    val chapterNumber: Int,
    val isChapterRead: Boolean,
    val previous: ChapterLinkState?,
    val next: ChapterLinkState?,
    val versionAbbreviation: String?,
    val content: ReaderContent,
    val chapters: List<ReaderChapterState>,
    val missingChapter: MissingChapterState?,
    val settings: ReaderSettingsState,
    val isLoadingPreviousChapter: Boolean,
    val isLoadingNextChapter: Boolean,
    val isOpeningStudy: Boolean,
    val focus: VerseFocusState?,
    val completedDay: Int?,
)
