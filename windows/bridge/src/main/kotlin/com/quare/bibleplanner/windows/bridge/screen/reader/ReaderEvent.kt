package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.read.presentation.model.ChapterStudyEntrySource
import com.quare.bibleplanner.feature.read.presentation.model.VersePick
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ReaderEvent {
    @Serializable
    @SerialName("back")
    data object Back : ReaderEvent

    @Serializable
    @SerialName("retry")
    data object Retry : ReaderEvent

    @Serializable
    @SerialName("toggleRead")
    data class ToggleRead(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReaderEvent

    // Why: a chapter heard to its end, which is only ever marked: a second click never turns it back to unread.
    @Serializable
    @SerialName("markHeard")
    data class MarkHeard(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReaderEvent

    @Serializable
    @SerialName("openPrevious")
    data object OpenPrevious : ReaderEvent

    @Serializable
    @SerialName("openNext")
    data object OpenNext : ReaderEvent

    @Serializable
    @SerialName("openAppearance")
    data object OpenAppearance : ReaderEvent

    @Serializable
    @SerialName("openVersions")
    data object OpenVersions : ReaderEvent

    @Serializable
    @SerialName("openAnnotations")
    data object OpenAnnotations : ReaderEvent

    @Serializable
    @SerialName("download")
    data object Download : ReaderEvent

    @Serializable
    @SerialName("readDownloaded")
    data object ReadDownloaded : ReaderEvent

    // Why: the app tries again alone once the connection is back, so it is no click.
    @Serializable
    @SerialName("connectionFixed")
    data object ConnectionFixed : ReaderEvent

    @Serializable
    @SerialName("showChapter")
    data class ShowChapter(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReaderEvent

    @Serializable
    @SerialName("reachStart")
    data object ReachStart : ReaderEvent

    @Serializable
    @SerialName("reachEnd")
    data object ReachEnd : ReaderEvent

    @Serializable
    @SerialName("dismissCompletion")
    data object DismissCompletion : ReaderEvent

    @Serializable
    @SerialName("finishFocus")
    data object FinishFocus : ReaderEvent

    // Why: a click on a verse's number, which names the verse and no word. A finger's has no pick: it adds, as on a phone.
    @Serializable
    @SerialName("clickVerse")
    data class ClickVerse(
        val bookId: BookId,
        val chapterNumber: Int,
        val verseNumber: Int,
        val pick: VersePick?,
    ) : ReaderEvent

    // Why: a click on the text, for the verse or for the phrase being selected, with the pick of ClickVerse.
    @Serializable
    @SerialName("clickWord")
    data class ClickWord(
        val bookId: BookId,
        val chapterNumber: Int,
        val position: WordPosition,
        val pick: VersePick?,
    ) : ReaderEvent

    // Why: a double click, which selects the word alone.
    @Serializable
    @SerialName("holdWord")
    data class HoldWord(
        val bookId: BookId,
        val chapterNumber: Int,
        val position: WordPosition,
    ) : ReaderEvent

    // Why: sent as the mouse moves, with the start where it went down.
    @Serializable
    @SerialName("dragPhrase")
    data class DragPhrase(
        val bookId: BookId,
        val chapterNumber: Int,
        val start: WordPosition,
        val end: WordPosition,
    ) : ReaderEvent

    // Why: one line less or more, so two clicks close together both count.
    @Serializable
    @SerialName("stepRuler")
    data class StepRuler(
        val delta: Int,
    ) : ReaderEvent

    @Serializable
    @SerialName("dismissRuler")
    data object DismissRuler : ReaderEvent

    @Serializable
    @SerialName("openStudy")
    data class OpenStudy(
        val bookId: BookId,
        val chapterNumber: Int,
        val source: ChapterStudyEntrySource,
    ) : ReaderEvent

    @Serializable
    @SerialName("openNote")
    data class OpenNote(
        val bookId: BookId,
        val chapterNumber: Int,
        val verseNumber: Int,
    ) : ReaderEvent
}
