package com.quare.bibleplanner.core.verseannotations.di

import com.quare.bibleplanner.core.verseannotations.data.datasource.InMemoryNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: a browser has no folder for the drawings, so it downloads the ones it shows.
internal actual val platformVerseAnnotationsModule: Module = module {
    single<NoteDrawingFileStore> { InMemoryNoteDrawingFileStore() }
}
