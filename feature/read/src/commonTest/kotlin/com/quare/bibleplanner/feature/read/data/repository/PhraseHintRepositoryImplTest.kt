package com.quare.bibleplanner.feature.read.data.repository

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class PhraseHintRepositoryImplTest {
    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var repository: PhraseHintRepositoryImpl

    @BeforeTest
    fun setUp() {
        dataStore = FakePreferencesDataStore(emptyPreferences())
        repository = PhraseHintRepositoryImpl(dataStore)
    }

    @Test
    fun `GIVEN nothing stored WHEN observing THEN the hint is pending`() = runTest {
        // When
        val isPending = repository.observeIsPending().first()

        // Then
        assertTrue(isPending)
    }

    @Test
    fun `GIVEN someone observing WHEN the hint is seen twice THEN reports once that it is gone`() = runTest {
        // Given
        val emissions = mutableListOf<Boolean>()
        backgroundScope.launch { repository.observeIsPending().collect { isPending -> emissions += isPending } }
        runCurrent()

        // When
        repository.setAsSeen()
        runCurrent()
        repository.setAsSeen()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(true, false),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN a seen hint WHEN the app opens again THEN it is still gone`() = runTest {
        // Given
        repository.setAsSeen()

        // When
        val isPending = PhraseHintRepositoryImpl(dataStore).observeIsPending().first()

        // Then
        assertFalse(isPending)
    }
}
