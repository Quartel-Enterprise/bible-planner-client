package com.quare.bibleplanner.feature.read.fixture

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.feature.read.fake.FakePhraseHighlights
import com.quare.bibleplanner.feature.read.fake.FakePhraseHintRepository
import com.quare.bibleplanner.feature.read.fake.FakeVerseSelectionStore
import com.quare.bibleplanner.feature.read.presentation.model.PhraseHandle
import com.quare.bibleplanner.feature.read.presentation.model.PhrasePromptsUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.VerseHighlightRangeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VersePick
import com.quare.bibleplanner.feature.read.presentation.selection.ReadSelectionHandlerFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

/**
 * A reader showing Genesis 1 and 2, whose gestures land on words rather than on offsets. In both chapters the words
 * "earth was" of the second verse are highlighted. The dash of the third verse is a place that reaches no word.
 */
internal class ReadSelectionReader(
    testScope: TestScope,
    isHintPending: Boolean,
) {
    private val texts = listOf(
        "In the beginning God created",
        "The earth was formless",
        "Light — appeared then",
    )
    private val chapters = listOf(createChapter(1), createChapter(2))
    private val selectionStore = FakeVerseSelectionStore()
    private val navigator = Navigator()
    private val recordedCommands = mutableListOf<NavigationCommand>()
    private val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()

    val chapter: ChapterRef = chapters.first().chapter
    val otherChapter: ChapterRef = chapters.last().chapter
    val phraseHighlights = FakePhraseHighlights()
    val commands: List<NavigationCommand> = recordedCommands
    val trackedEvents: List<Pair<String, Map<String, Any>>> = recordedEvents
    val handler = ReadSelectionHandlerFactory(
        selectionUseCases = readSelectionUseCases(
            selectionStore = selectionStore,
            phraseHighlights = phraseHighlights,
        ),
        phraseHintRepository = FakePhraseHintRepository(isHintPending),
        navigator = navigator,
        trackEvent = { name, params -> recordedEvents += name to params },
    ).create(testScope.backgroundScope)
    val selection: VerseSelection?
        get() = selectionStore.selection.value

    init {
        testScope.backgroundScope.launch { navigator.commands.collect { command -> recordedCommands += command } }
    }

    fun hold(
        verseNumber: Int,
        word: String,
    ) {
        onEvent(
            ReadPhraseUiEvent.OnVerseTextHold(
                chapter = chapter,
                position = positionInside(
                    verseNumber = verseNumber,
                    word = word,
                ),
            ),
        )
    }

    fun tap(
        verseNumber: Int,
        word: String,
        tappedChapter: ChapterRef = chapter,
    ) {
        onEvent(
            ReadPhraseUiEvent.OnVerseTextClick(
                chapter = tappedChapter,
                position = positionInside(
                    verseNumber = verseNumber,
                    word = word,
                ),
            ),
        )
    }

    fun toggleVerse(verseNumber: Int) {
        handler.toggleVerse(
            chapter = chapter,
            verseNumber = verseNumber,
        )
    }

    fun pickNumber(
        verseNumber: Int,
        pick: VersePick,
        pickedChapter: ChapterRef = chapter,
        shownChapters: List<ReadChapterUiModel> = chapters,
    ) {
        handler.pickVerse(
            event = ReadUiEvent.OnVersePick(
                chapter = pickedChapter,
                verseNumber = verseNumber,
                pick = pick,
            ),
            chapters = shownChapters,
        )
    }

    fun pickWord(
        verseNumber: Int,
        word: String,
        pick: VersePick,
        pickedChapter: ChapterRef = chapter,
    ) {
        onEvent(
            ReadPhraseUiEvent.OnVerseTextPick(
                chapter = pickedChapter,
                position = positionInside(
                    verseNumber = verseNumber,
                    word = word,
                ),
                pick = pick,
            ),
        )
    }

    fun drag(
        start: VersePosition,
        end: VersePosition,
    ) {
        onEvent(
            ReadPhraseUiEvent.OnPhraseDrag(
                chapter = chapter,
                start = start,
                end = end,
            ),
        )
    }

    fun moveHandle(
        handle: PhraseHandle,
        position: VersePosition,
        movedChapter: ChapterRef = chapter,
    ) {
        onEvent(
            ReadPhraseUiEvent.OnPhraseHandleMove(
                chapter = movedChapter,
                handle = handle,
                position = position,
            ),
        )
    }

    fun strokeWithStylus(
        start: VersePosition,
        end: VersePosition,
    ) {
        onEvent(
            ReadPhraseUiEvent.OnStylusStroke(
                chapter = chapter,
                start = start,
                end = end,
            ),
        )
    }

    fun onEvent(event: ReadPhraseUiEvent) {
        handler.onEvent(
            event = event,
            chapters = chapters,
        )
    }

    suspend fun getPrompts(): PhrasePromptsUiModel = handler.prompts.first()

    // Why: one letter in, since the text layout seldom reports the first letter of the word that was touched.
    fun positionInside(
        verseNumber: Int,
        word: String,
    ): VersePosition = VersePosition(
        verseNumber = verseNumber,
        offset = texts[verseNumber - 1].indexOf(word) + if (word.length > 1) 1 else 0,
    )

    // The first point outside the word: a press on the outer half of its last letter is told as this offset too.
    fun positionAfter(
        verseNumber: Int,
        word: String,
    ): VersePosition = VersePosition(
        verseNumber = verseNumber,
        offset = texts[verseNumber - 1].indexOf(word) + word.length,
    )

    private fun createChapter(chapterNumber: Int): ReadChapterUiModel {
        val base = readChapter(
            chapterNumber = chapterNumber,
            verseCount = texts.size,
        )
        return base.copy(
            verses = base.verses.mapIndexed { index, verse ->
                val text = texts[index]
                val highlightStart = text.indexOf(HIGHLIGHTED_WORDS)
                verse.copy(
                    text = text,
                    highlightRanges = if (highlightStart < 0) {
                        emptyList()
                    } else {
                        listOf(
                            VerseHighlightRangeUiModel(
                                start = highlightStart,
                                endExclusive = highlightStart + HIGHLIGHTED_WORDS.length,
                                color = HighlightColor.Preset(PresetHighlightColor.GREEN),
                            ),
                        )
                    },
                )
            },
        )
    }

    private companion object {
        const val HIGHLIGHTED_WORDS = "earth was"
    }
}
