@file:JsExport

package com.quare.bibleplanner.bridge

/*
 * Why: TypeScript can't read a Kotlin Duration, a List or the listening enums, so the player crosses as plain values.
 * status is the ListeningStatusModel in lower case ("playing", "needs_sign_in"). The times are the clock texts the other
 * UIs show ("1:05"). wordTarget is what the word being read belongs to ("chapter_book", "chapter_number", "heading" or
 * "verse"), and wordStart and wordEnd its UTF-16 offsets in that heading's or verse's text, null when no word is being
 * read. dayChapterCount and dayChapterIndex say where the chapter stands in today's reading, null outside it.
 */
class JsListeningPlayer internal constructor(
    val chapter: JsListeningChapter,
    val verseNumber: Int?,
    val verseText: String?,
    val wordTarget: String?,
    val wordStart: Int?,
    val wordEnd: Int?,
    val hasWordTimings: Boolean,
    val verseIndex: Int,
    val verseCount: Int,
    val status: String,
    val canSkip: Boolean,
    val progress: Double,
    val elapsedText: String,
    val remainingText: String,
    val totalText: String,
    val bibleVersionId: String,
    val versionAbbreviation: String,
    val dayChapterCount: Int?,
    val dayChapterIndex: Int?,
    val lockedChapter: JsListeningChapter?,
)

// Why: a key that skips, named as the episode player's shortcuts name it, and its seconds, back when negative.
class JsListeningSkipKey internal constructor(
    val key: String,
    val seconds: Int,
)

// Why: bookId is the BookId name ("GEN").
class JsListeningChapter internal constructor(
    val bookId: String,
    val chapterNumber: Int,
)

/*
 * Why: the chapter that finished playing and isn't marked read yet, which the reader offers to mark; playingChapter is
 * the one that went on playing after it, null when listening stopped there.
 */
class JsListeningFinishOffer internal constructor(
    val chapter: JsListeningChapter,
    val playingChapter: JsListeningChapter?,
)

/*
 * Why: listening as the reader sees it. isAvailable is the Remote Config switch for the selected version; player is the
 * session, whichever chapter it plays, null while nothing plays.
 */
class JsReadListeningState internal constructor(
    val isAvailable: Boolean,
    val player: JsListeningPlayer?,
    val miniPlayer: JsListeningPlayer?,
    val finishOffer: JsListeningFinishOffer?,
)

/*
 * Why: the player sheet. sleepTimerOption is the ListeningSleepTimerOption's key ("fifteen_minutes"), with every option
 * in sleepTimerOptions, and sleepTimerRemaining the countdown's clock text while one runs. previousChapter and
 * nextChapter are the chapters the skip buttons reach, null where there is none.
 */
class JsListeningPlayerState internal constructor(
    val player: JsListeningPlayer?,
    val previousChapter: JsListeningChapter?,
    val nextChapter: JsListeningChapter?,
    val speed: Double,
    val skipKeys: Array<JsListeningSkipKey>,
    val speedOptions: Array<Double>,
    val sleepTimerOption: String,
    val sleepTimerOptions: Array<String>,
    val sleepTimerRemaining: String?,
    val isAutoNextEnabled: Boolean,
    val isWordHighlightEnabled: Boolean,
)
