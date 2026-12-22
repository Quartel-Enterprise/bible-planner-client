package com.quare.bibleplanner.core.verseannotations.di

import com.quare.bibleplanner.core.utils.ioDispatcher
import com.quare.bibleplanner.core.verseannotations.data.datasource.DiskNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingDirectory
import kotlinx.io.files.Path
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

private const val FALLBACK_DIRECTORY_NAME = "com.quare.bibleplanner"

// Why: outside its sandbox the Mac app shares Application Support with every other, so the folder is under its own id.
internal actual val platformVerseAnnotationsModule: Module = module {
    single<NoteDrawingFileStore> {
        val applicationSupport = NSSearchPathForDirectoriesInDomains(
            directory = NSApplicationSupportDirectory,
            domainMask = NSUserDomainMask,
            expandTilde = true,
        ).first() as String
        DiskNoteDrawingFileStore(
            directory = NoteDrawingDirectory(
                Path(
                    base = applicationSupport,
                    parts = arrayOf(
                        NSBundle.mainBundle.bundleIdentifier ?: FALLBACK_DIRECTORY_NAME,
                        NOTE_DRAWINGS_DIRECTORY,
                    ),
                ),
            ),
            dispatcher = ioDispatcher,
        )
    }
}
