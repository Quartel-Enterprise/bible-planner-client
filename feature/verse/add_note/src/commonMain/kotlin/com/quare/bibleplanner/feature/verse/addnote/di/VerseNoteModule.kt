package com.quare.bibleplanner.feature.verse.addnote.di

import com.quare.bibleplanner.feature.verse.addnote.presentation.NoteMarginViewModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.VerseNoteViewModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.mapper.NoteMarginUiStateMapper
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val verseNoteModule = module {
    factoryOf(::NoteMarginUiStateMapper)
    viewModelOf(::VerseNoteViewModel)
    viewModelOf(::NoteMarginViewModel)
}
