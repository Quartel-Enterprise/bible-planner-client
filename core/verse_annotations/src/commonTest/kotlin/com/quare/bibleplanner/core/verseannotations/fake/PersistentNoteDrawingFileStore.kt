package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.verseannotations.data.datasource.InMemoryNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore

// Behaves like the store of the apps, which keep every drawing, without touching the disk.
internal class PersistentNoteDrawingFileStore : NoteDrawingFileStore by InMemoryNoteDrawingFileStore() {
    override val isPersistent: Boolean = true
}
