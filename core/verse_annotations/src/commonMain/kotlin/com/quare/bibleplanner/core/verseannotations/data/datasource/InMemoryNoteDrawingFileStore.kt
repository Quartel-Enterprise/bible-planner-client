package com.quare.bibleplanner.core.verseannotations.data.datasource

import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

internal class InMemoryNoteDrawingFileStore : NoteDrawingFileStore {
    private val texts = MutableStateFlow(emptyMap<NoteDrawingFile, String>())

    override val isPersistent: Boolean = false

    override val revision: StateFlow<Int>
        field = MutableStateFlow(0)

    override suspend fun fetchFiles(): List<NoteDrawingFile> = texts.value.keys.toList()

    override suspend fun readOrNull(file: NoteDrawingFile): String? = texts.value[file]

    override suspend fun write(
        file: NoteDrawingFile,
        text: String,
    ) {
        texts.update { it + (file to text) }
        revision.update(Int::inc)
    }

    override suspend fun delete(file: NoteDrawingFile) {
        texts.update { it - file }
        revision.update(Int::inc)
    }

    override suspend fun deleteAll() {
        texts.value = emptyMap()
        revision.update(Int::inc)
    }
}
