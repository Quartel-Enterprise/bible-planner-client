package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningFinishOfferUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningMiniPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningSkipKey
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiState

// Why: the listening presenters' mapping, in a file that isn't @JsExport so its helpers stay out of the library's exports.

// Why: the same on every playback tick, so it is made once.
private val skipKeys: Array<JsListeningSkipKey> = ListeningSkipKey.entries
    .map { skipKey -> skipKey.toJs() }
    .toTypedArray()

/*
 * Why: the mini player's controls, which the reader's and the root's mini players send alike, by the key React gives:
 * "open", "play_pause", "next_verse", "close", "unavailable_action" or "unlock_next". One this app doesn't know (a
 * newer web build) is null, and ignored.
 */
internal fun toMiniPlayerEvent(key: String): ListeningMiniPlayerUiEvent? = when (key) {
    "open" -> ReadListeningUiEvent.OnMiniPlayerClick
    "play_pause" -> ReadListeningUiEvent.OnPlayPauseClick
    "next_verse" -> ReadListeningUiEvent.OnNextVerseClick
    "close" -> ReadListeningUiEvent.OnCloseClick
    "unavailable_action" -> ReadListeningUiEvent.OnUnavailableActionClick
    "unlock_next" -> ReadListeningUiEvent.OnUnlockNextClick
    else -> null
}

// Why: the key both players' sleep timer options cross as; one this app doesn't know (a newer web build) is null.
internal fun String.toSleepTimerOptionOrNull(): ListeningSleepTimerOption? =
    ListeningSleepTimerOption.entries.find { it.key == this }

internal fun ReadListeningUiState.toJs(): JsReadListeningState = JsReadListeningState(
    isAvailable = isAvailable,
    player = player?.toJs(),
    miniPlayer = miniPlayer?.toJs(),
    finishOffer = finishOffer?.toJs(),
)

internal fun ChapterListeningPlayerUiState.toJs(): JsListeningPlayerState = JsListeningPlayerState(
    player = player?.toJs(),
    previousChapter = previousChapter?.toJs(),
    nextChapter = nextChapter?.toJs(),
    speed = speed.toDouble(),
    skipKeys = skipKeys,
    speedOptions = speedOptions.map(Float::toDouble).toTypedArray(),
    sleepTimerOption = sleepTimer.selectedOption.key,
    sleepTimerOptions = ListeningSleepTimerOption.entries.map(ListeningSleepTimerOption::key).toTypedArray(),
    sleepTimerRemaining = sleepTimer.remainingClockText,
    isAutoNextEnabled = isAutoNextEnabled,
    isWordHighlightEnabled = isWordHighlightEnabled,
)

internal fun ListeningPlayerUiModel.toJs(): JsListeningPlayer {
    val span = spokenWordSpan
    return JsListeningPlayer(
        chapter = chapter.toJs(),
        verseNumber = verseNumber,
        verseText = verseText,
        wordTarget = span?.target?.name?.lowercase(),
        wordStart = span?.start,
        wordEnd = span?.endExclusive,
        hasWordTimings = hasWordTimings,
        verseIndex = verseIndex,
        verseCount = verseCount,
        status = status.name.lowercase(),
        canSkip = canSkip,
        progress = progress.toDouble(),
        elapsedText = elapsedClockText,
        remainingText = remainingClockText,
        totalText = totalClockText,
        bibleVersionId = bibleVersionId,
        versionAbbreviation = versionAbbreviation,
        dayChapterCount = dayProgress?.chapters?.size,
        dayChapterIndex = dayProgress?.currentIndex,
        lockedChapter = lockedChapter?.toJs(),
    )
}

private fun ListeningSkipKey.toJs(): JsListeningSkipKey = JsListeningSkipKey(
    key = key,
    seconds = seconds,
)

private fun ListeningFinishOfferUiModel.toJs(): JsListeningFinishOffer = JsListeningFinishOffer(
    chapter = chapter.toJs(),
    playingChapter = playingChapter?.toJs(),
)

private fun ChapterLocationModel.toJs(): JsListeningChapter = JsListeningChapter(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
)
