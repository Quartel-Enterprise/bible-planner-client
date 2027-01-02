package com.quare.bibleplanner.core.readingreminder.data.repository

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ReadingReminderOfferRepositoryImplTest {
    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var repository: ReadingReminderOfferRepositoryImpl

    @Test
    fun `GIVEN nothing stored WHEN reading the answer THEN the offer is not answered`() = runTest {
        // When
        val isAnswered = repository.isAnswered()

        // Then
        assertFalse(isAnswered)
    }

    @Test
    fun `GIVEN an offer not answered WHEN answering it THEN it is answered`() = runTest {
        // When
        repository.setAnswered()

        // Then
        assertTrue(repository.isAnswered())
    }

    @Test
    fun `GIVEN an offer answered before WHEN the app starts again THEN it is still answered`() = runTest {
        // Given
        repository.setAnswered()

        // When
        val isAnswered = ReadingReminderOfferRepositoryImpl(dataStore).isAnswered()

        // Then
        assertTrue(isAnswered)
    }

    @BeforeTest
    fun setUp() {
        dataStore = FakePreferencesDataStore(emptyPreferences())
        repository = ReadingReminderOfferRepositoryImpl(dataStore)
    }
}
