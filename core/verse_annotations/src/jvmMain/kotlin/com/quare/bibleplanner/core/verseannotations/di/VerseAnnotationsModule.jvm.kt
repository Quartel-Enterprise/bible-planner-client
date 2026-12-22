package com.quare.bibleplanner.core.verseannotations.di

import com.quare.bibleplanner.core.utils.ioDispatcher
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import com.quare.bibleplanner.core.verseannotations.data.datasource.DiskNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingDirectory
import kotlinx.io.files.Path
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformVerseAnnotationsModule: Module = module {
    single<NoteDrawingFileStore> {
        DiskNoteDrawingFileStore(
            directory = NoteDrawingDirectory(Path(resolveAppDataDirectory().path, NOTE_DRAWINGS_DIRECTORY)),
            dispatcher = ioDispatcher,
        )
    }
}
