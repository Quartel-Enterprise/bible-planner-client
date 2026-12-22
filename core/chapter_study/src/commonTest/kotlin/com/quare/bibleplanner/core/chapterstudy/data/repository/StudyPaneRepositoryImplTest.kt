package com.quare.bibleplanner.core.chapterstudy.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class StudyPaneRepositoryImplTest {
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: StudyPaneRepositoryImpl

    @Test
    fun `GIVEN nothing saved WHEN observing THEN the pane is closed`() = runTest {
        // Given
        prepareScenario()

        // When
        val isOpen = repository.observeIsOpen().first()

        // Then
        assertFalse(isOpen)
    }

    @Test
    fun `GIVEN a pane that was opened WHEN observing after a restart THEN it is still open`() = runTest {
        // Given
        prepareScenario()
        repository.setOpen(true)
        val restartedRepository = StudyPaneRepositoryImpl(dataStore)

        // When
        val isOpen = restartedRepository.observeIsOpen().first()

        // Then
        assertTrue(isOpen)
    }

    @Test
    fun `GIVEN a pane opened and then closed WHEN observing after a restart THEN it is still closed`() = runTest {
        // Given
        prepareScenario()
        repository.setOpen(true)
        repository.setOpen(false)
        val restartedRepository = StudyPaneRepositoryImpl(dataStore)

        // When
        val isOpen = restartedRepository.observeIsOpen().first()

        // Then
        assertFalse(isOpen)
    }

    @Test
    fun `GIVEN two observers of a closed pane WHEN opening it THEN both hear it opened`() = runTest {
        // Given
        prepareScenario()
        val firstObserver = collectIsOpen()
        val secondObserver = collectIsOpen()

        // When
        repository.setOpen(true)
        runCurrent()

        // Then
        val expected = listOf(false, true)
        assertEquals(
            expected = expected,
            actual = firstObserver,
        )
        assertEquals(
            expected = expected,
            actual = secondObserver,
        )
    }

    @Test
    fun `GIVEN an observer of an open pane WHEN closing it THEN the observer hears it closed`() = runTest {
        // Given
        prepareScenario()
        repository.setOpen(true)
        val observer = collectIsOpen()

        // When
        repository.setOpen(false)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(true, false),
            actual = observer,
        )
    }

    @Test
    fun `GIVEN an observer of the pane WHEN another preference changes THEN the observer hears nothing new`() =
        runTest {
            // Given
            prepareScenario()
            val observer = collectIsOpen()

            // When
            dataStore.write(
                key = booleanPreferencesKey("another_preference"),
                value = true,
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(false),
                actual = observer,
            )
        }

    @Test
    fun `GIVEN preferences that can not be read WHEN observing THEN the pane is closed`() = runTest {
        // Given
        prepareScenario(dataStore = UnreadableDataStore(FakePreferencesDataStore(emptyPreferences())))

        // When
        val values = repository.observeIsOpen().toList()

        // Then
        assertEquals(
            expected = listOf(false),
            actual = values,
        )
    }

    @Test
    fun `GIVEN an open pane WHEN reading fails while observing THEN the pane counts as closed`() = runTest {
        // Given
        val storedPreferences = FakePreferencesDataStore(emptyPreferences())
        StudyPaneRepositoryImpl(storedPreferences).setOpen(true)
        prepareScenario(
            dataStore = UnreadableDataStore(
                delegate = storedPreferences,
                readsBeforeFailure = 1,
            ),
        )

        // When
        val values = repository.observeIsOpen().toList()

        // Then
        assertEquals(
            expected = listOf(true, false),
            actual = values,
        )
    }

    private fun TestScope.collectIsOpen(): List<Boolean> {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch { repository.observeIsOpen().collect { isOpen -> values += isOpen } }
        runCurrent()
        return values
    }

    private fun prepareScenario(dataStore: DataStore<Preferences> = FakePreferencesDataStore(emptyPreferences())) {
        this.dataStore = dataStore
        repository = StudyPaneRepositoryImpl(dataStore)
    }
}

private class UnreadableDataStore(
    delegate: DataStore<Preferences>,
    readsBeforeFailure: Int = 0,
) : DataStore<Preferences> by delegate {
    override val data: Flow<Preferences> = flow {
        repeat(readsBeforeFailure) { emit(delegate.data.first()) }
        throw IOException("The preferences file can't be read")
    }
}
