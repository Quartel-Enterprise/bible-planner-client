package com.quare.bibleplanner.core.verseannotations.data.datasource

import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFile
import kotlinx.coroutines.flow.StateFlow

/*
 * Why: a file's name carries its version and what is left to do with it, so the database needs neither a table nor more
 * columns for the drawings, and a drawing is only read when its version is the one the note's row names.
 */
internal interface NoteDrawingFileStore {
    // Why: the browser keeps drawings in memory only, so there each is downloaded when a screen asks for it.
    val isPersistent: Boolean

    // Why: counts the changes, so whoever shows a drawing looks again when its file arrives.
    val revision: StateFlow<Int>

    suspend fun fetchFiles(): List<NoteDrawingFile>

    suspend fun readOrNull(file: NoteDrawingFile): String?

    suspend fun write(
        file: NoteDrawingFile,
        text: String,
    )

    suspend fun delete(file: NoteDrawingFile)

    suspend fun deleteAll()
}
