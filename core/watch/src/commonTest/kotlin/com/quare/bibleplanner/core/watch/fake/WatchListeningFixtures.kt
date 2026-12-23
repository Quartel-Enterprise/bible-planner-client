package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterChangeCause
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningModeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningVerseModel
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

// Differs from the selected version of the tests on purpose, so a screen that names the wrong one fails.
internal const val SESSION_VERSION_ID = "session_version"

internal fun chapterLocation(
    bookId: BookId,
    chapterNumber: Int,
): ChapterLocationModel = ChapterLocationModel(
    bookId = bookId,
    chapterNumber = chapterNumber,
)

internal fun wholeChapterSegment(chapter: ChapterLocationModel): ListeningSegmentModel = ListeningSegmentModel(
    chapter = chapter,
    startVerse = null,
    endVerse = null,
)

internal fun storedBook(
    bookId: BookId,
    chapterCount: Int,
    readChapters: Set<Int>,
): BookDataModel = BookDataModel(
    id = bookId,
    chapters = (1..chapterCount).map { number ->
        BookChapterModel(
            number = number,
            verses = emptyList(),
            isRead = number in readChapters,
            readUpdatedAt = null,
        )
    },
    isRead = false,
    isFavorite = false,
)

// Verses of the same length, one after the other, whose text names their number.
internal fun listeningVerses(
    count: Int,
    verseDuration: Duration = 1.minutes,
): List<ListeningVerseModel> = (1..count).map { number ->
    ListeningVerseModel(
        number = number,
        text = "Verse $number",
        start = verseDuration * (number - 1),
        end = verseDuration * number,
        words = emptyList(),
    )
}

// With no day it is a chapter playing by itself.
internal fun listeningSession(
    chapter: ChapterLocationModel,
    status: ListeningStatusModel,
    day: ListeningDayModel? = null,
    verses: List<ListeningVerseModel> = listeningVerses(count = 3),
    finishedChapter: ChapterLocationModel? = null,
): ListeningSessionModel = ListeningSessionModel(
    mode = if (day == null) ListeningModeModel.CHAPTER else ListeningModeModel.DAY_READING,
    day = day,
    segment = wholeChapterSegment(chapter),
    bibleVersionId = SESSION_VERSION_ID,
    shouldForceCanonOrder = false,
    verses = verses,
    verseIndex = 0,
    verseProgress = 0f,
    wordIndex = null,
    status = status,
    chapterChangeCause = ChapterChangeCause.START,
    finishedChapter = finishedChapter,
    lockedSegment = null,
)

internal fun listeningState(
    session: ListeningSessionModel?,
    speed: Float = 1f,
    sleepTimer: ListeningSleepTimerModel = ListeningSleepTimerModel.Off,
): ChapterListeningStateModel = ChapterListeningStateModel(
    session = session,
    settings = ChapterListeningSettingsModel(
        speed = speed,
        isAutoNextEnabled = true,
        isWordHighlightEnabled = true,
    ),
    sleepTimer = sleepTimer,
)
