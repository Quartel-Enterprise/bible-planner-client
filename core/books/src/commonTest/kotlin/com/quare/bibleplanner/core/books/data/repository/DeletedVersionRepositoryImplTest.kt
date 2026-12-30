package com.quare.bibleplanner.core.books.data.repository

import com.quare.bibleplanner.core.books.fake.InMemoryPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeletedVersionRepositoryImplTest {
    @Test
    fun `GIVEN a new device WHEN a version is deleted THEN remembers it from then on`() = runTest {
        // Given
        val dataStore = InMemoryPreferencesDataStore()
        val repository = DeletedVersionRepositoryImpl(dataStore)
        val before = repository.observeHasDeletedVersion().first()

        // When
        repository.setVersionDeleted()

        // Then
        val after = DeletedVersionRepositoryImpl(dataStore).observeHasDeletedVersion().first()
        assertEquals(listOf(false, true), listOf(before, after))
    }
}
