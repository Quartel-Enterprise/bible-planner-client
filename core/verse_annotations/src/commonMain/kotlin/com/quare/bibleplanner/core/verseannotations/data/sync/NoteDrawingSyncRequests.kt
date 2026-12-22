package com.quare.bibleplanner.core.verseannotations.data.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

internal class NoteDrawingSyncRequests {
    // Why: the notes whose drawing a screen asked for, the only ones a browser downloads.
    val noteIds: StateFlow<Set<String>>
        field = MutableStateFlow(emptySet<String>())

    // Why: opening the same note again asks for its drawing again, which the set alone can't tell.
    val downloadCount: StateFlow<Int>
        field = MutableStateFlow(0)

    // Why: a clear leaves its file after the note's row changed, so the row alone would wake the sync too early.
    val removalCount: StateFlow<Int>
        field = MutableStateFlow(0)

    fun addNote(noteId: String) {
        noteIds.update { it + noteId }
        downloadCount.update(Int::inc)
    }

    fun clearNotes() {
        noteIds.value = emptySet()
    }

    fun requestRemoval() {
        removalCount.update(Int::inc)
    }
}
