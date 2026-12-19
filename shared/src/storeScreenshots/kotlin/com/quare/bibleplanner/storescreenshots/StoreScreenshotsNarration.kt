package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioVerseModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioWordModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// Why: when the silent narration reads each verse of Genesis 1, which is all the reader shows of it.
internal object StoreScreenshotsNarration {
    private const val VERSES = 12
    private const val SECOND_VERSE_SECONDS = 60
    private const val VERSE_SECONDS = 8

    private val spokenWord = Regex("\\S+")
    private val wordDuration = 130.milliseconds
    private val letterDuration = 45.milliseconds
    private val versePause = 450.milliseconds

    // Why: the first verse passes before a screenshot is taken, so the reader shows the second one being read.
    fun createStillVerses(): List<ChapterAudioVerseModel> = List(VERSES) { index ->
        createVerse(
            number = index + 1,
            start = getStillStart(index),
            end = getStillStart(index + 1),
            words = emptyList(),
        )
    }

    // Why: the store video shows the words light up one by one, at about the pace the app's voice reads them.
    fun createSpokenVerses(texts: List<String>): List<ChapterAudioVerseModel> {
        var position = Duration.ZERO
        return texts.mapIndexed { index, text ->
            val start = position
            val words = spokenWord
                .findAll(text)
                .map { match ->
                    val wordStart = position
                    position += wordDuration + letterDuration * match.value.length
                    ChapterAudioWordModel(
                        offset = match.range.first + match.value.indexOfFirst(Char::isLetterOrDigit).coerceAtLeast(0),
                        start = wordStart,
                        end = position,
                    )
                }.toList()
            position += versePause
            createVerse(
                number = index + 1,
                start = start,
                end = position,
                words = words,
            )
        }
    }

    private fun createVerse(
        number: Int,
        start: Duration,
        end: Duration,
        words: List<ChapterAudioWordModel>,
    ): ChapterAudioVerseModel = ChapterAudioVerseModel(
        number = number,
        headingStart = null,
        headingWords = emptyList(),
        start = start,
        end = end,
        words = words,
    )

    private fun getStillStart(index: Int): Duration = when (index) {
        0 -> Duration.ZERO
        1 -> 1.seconds
        else -> (SECOND_VERSE_SECONDS + (index - 2) * VERSE_SECONDS).seconds
    }
}
