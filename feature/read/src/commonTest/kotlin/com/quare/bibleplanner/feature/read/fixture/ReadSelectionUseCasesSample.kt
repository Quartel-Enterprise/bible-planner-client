package com.quare.bibleplanner.feature.read.fixture

import com.quare.bibleplanner.feature.read.domain.usecase.ReadSelectionUseCases
import com.quare.bibleplanner.feature.read.fake.FakePhraseHighlights
import com.quare.bibleplanner.feature.read.fake.FakeVerseSelectionStore
import com.quare.bibleplanner.feature.read.fake.SnappingGetPhraseFragments

internal fun readSelectionUseCases(
    selectionStore: FakeVerseSelectionStore,
    phraseHighlights: FakePhraseHighlights,
): ReadSelectionUseCases = ReadSelectionUseCases(
    observeVerseSelection = { selectionStore.selection },
    toggleVerseSelection = { chapter, verseNumber ->
        selectionStore.toggle(
            chapter = chapter,
            verseNumber = verseNumber,
        )
    },
    selectVerses = selectionStore::selectVerses,
    clearVerseSelection = { selectionStore.clear() },
    getPhraseFragments = SnappingGetPhraseFragments,
    selectPhrase = selectionStore::selectPhrase,
    loadLastHighlightColor = { phraseHighlights.lastColor },
    applyPhraseHighlight = { fragments, color ->
        phraseHighlights.apply(
            fragments = fragments,
            color = color,
        )
    },
    undoPhraseHighlight = { edit -> phraseHighlights.undo(edit) },
)
