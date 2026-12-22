package com.quare.bibleplanner.core.verseannotations.data.datasource

import kotlin.test.Test
import kotlin.test.assertFalse

internal class InMemoryNoteDrawingFileStoreTest : NoteDrawingFileStoreContract() {
    override fun createStore(): NoteDrawingFileStore = InMemoryNoteDrawingFileStore()

    @Test
    fun `GIVEN the browser store WHEN asking if it lasts THEN says it does not`() {
        // Given
        val store = createStore()

        // When
        val isPersistent = store.isPersistent

        // Then
        assertFalse(isPersistent)
    }
}
