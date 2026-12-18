package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.model.BookMicrophone
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel

/*
 * Why: the Books and Episodes tabs search the same way (a corrected typo, a reference notice, voice search), so both
 * presenters cross those parts through these helpers, kept out of the library's exports.
 */
internal fun BookReferenceNoticeModel.toJs(): JsBookReferenceNotice = when (this) {
    is BookReferenceNoticeModel.ChapterNotFound -> JsBookReferenceNotice(
        kind = "chapter",
        bookName = bookName,
        chapterNumber = chapterNumber,
        verseNumber = null,
        count = chapterCount,
    )

    is BookReferenceNoticeModel.VerseNotFound -> JsBookReferenceNotice(
        kind = "verse",
        bookName = bookName,
        chapterNumber = chapterNumber,
        verseNumber = verseNumber,
        count = verseCount,
    )
}

internal fun <K : Any> SearchCorrectionModel<K>.toJs(idOf: (K) -> String): JsSearchCorrection = JsSearchCorrection(
    shownName = shownName,
    typedQuery = typedQuery,
    suggestions = suggestions
        .map { suggestion ->
            JsSearchSuggestion(
                id = idOf(suggestion.id),
                name = suggestion.name,
            )
        }.toTypedArray(),
)

// Why: the sheet the web draws: "hidden", "listening", "not_understood" or "microphone_denied".
internal fun BookVoiceSearchState.toJsKey(): String = when (this) {
    BookVoiceSearchState.Hidden -> "hidden"
    is BookVoiceSearchState.Listening -> "listening"
    BookVoiceSearchState.NotUnderstood -> "not_understood"
    BookVoiceSearchState.MicrophoneDenied -> "microphone_denied"
}

internal fun BookVoiceSearchState.toJsTranscript(): String =
    (this as? BookVoiceSearchState.Listening)?.transcript.orEmpty()

internal fun BookMicrophonePickerModel.toJs(): JsMicrophonePicker = JsMicrophonePicker(
    microphones = microphones
        .map { microphone ->
            JsMicrophone(
                id = microphone.id,
                name = microphone.name,
            )
        }.toTypedArray(),
    selectedId = selectedId,
)

// Why: failure is "not_understood", "microphone_denied" or "unavailable"; an unknown one is null, and ignored.
internal fun toVoiceSearchFailureOrNull(failure: String): BookVoiceSearchFailure? =
    BookVoiceSearchFailure.entries.find { it.key == failure }

// Why: ids and names are parallel arrays, since TypeScript can't build a Kotlin BookMicrophone.
internal fun toBookMicrophones(
    ids: Array<String>,
    names: Array<String>,
): List<BookMicrophone> = ids.zip(names) { id, name ->
    BookMicrophone(
        id = id,
        name = name,
    )
}
