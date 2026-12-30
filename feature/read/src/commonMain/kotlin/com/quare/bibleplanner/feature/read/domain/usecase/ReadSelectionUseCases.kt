package com.quare.bibleplanner.feature.read.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyPhraseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ClearVerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetPhraseFragments
import com.quare.bibleplanner.core.verseannotations.domain.usecase.LoadLastHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveVerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectPhrase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectVerses
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ToggleVerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.UndoPhraseHighlight

data class ReadSelectionUseCases(
    val observeVerseSelection: ObserveVerseSelection,
    val toggleVerseSelection: ToggleVerseSelection,
    val selectVerses: SelectVerses,
    val clearVerseSelection: ClearVerseSelection,
    val getPhraseFragments: GetPhraseFragments,
    val selectPhrase: SelectPhrase,
    val loadLastHighlightColor: LoadLastHighlightColor,
    val applyPhraseHighlight: ApplyPhraseHighlight,
    val undoPhraseHighlight: UndoPhraseHighlight,
)
