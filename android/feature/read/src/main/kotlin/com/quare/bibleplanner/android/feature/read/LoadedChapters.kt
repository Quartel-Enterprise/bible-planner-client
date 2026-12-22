package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

internal val ReadUiState.loadedChapters: List<ReadChapterUiModel>
    get() = (content as? ReadContentUiState.Success)?.chapters.orEmpty()

// Why: those of whole verses and of a phrase alike, by their item in the list.
internal fun ReadUiState.getSelectedVerseKeys(): List<String> {
    val phraseKey = phraseSelection?.let { phrase ->
        getVerseItemKey(
            chapter = phrase.chapter,
            verseNumber = phrase.start.verseNumber,
        )
    }
    val verseKeys = loadedChapters.flatMap { chapter ->
        chapter.verses.filter { it.isSelected }.map { verse ->
            getVerseItemKey(
                chapter = chapter.chapter,
                verseNumber = verse.number,
            )
        }
    }
    return listOfNotNull(phraseKey) + verseKeys
}
