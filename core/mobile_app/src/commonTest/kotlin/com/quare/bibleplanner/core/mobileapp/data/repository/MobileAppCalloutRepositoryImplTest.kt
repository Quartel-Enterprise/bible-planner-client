package com.quare.bibleplanner.core.mobileapp.data.repository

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

internal class MobileAppCalloutRepositoryImplTest {
    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var repository: MobileAppCalloutRepositoryImpl

    @BeforeTest
    fun setUp() {
        dataStore = FakePreferencesDataStore(initial = emptyPreferences())
        repository = MobileAppCalloutRepositoryImpl(dataStore = dataStore)
    }

    @Test
    fun `GIVEN nothing stored WHEN observing the dismissal THEN the callout is not dismissed`() = runTest {
        // When
        val isDismissed = repository.observeIsDismissed().first()

        // Then
        assertFalse(isDismissed)
    }

    @Test
    fun `GIVEN nothing stored WHEN dismissing THEN the callout is dismissed`() = runTest {
        // When
        repository.dismiss()

        // Then
        assertTrue(repository.observeIsDismissed().first())
    }

    @Test
    fun `GIVEN an already dismissed callout WHEN dismissing again THEN it stays dismissed`() = runTest {
        // Given
        repository.dismiss()

        // When
        repository.dismiss()

        // Then
        assertTrue(repository.observeIsDismissed().first())
    }

    @Test
    fun `GIVEN a dismissed callout WHEN the app starts again on the device THEN it is still dismissed`() = runTest {
        // Given
        repository.dismiss()
        val repositoryAfterRestart = MobileAppCalloutRepositoryImpl(dataStore = dataStore)

        // When
        val isDismissed = repositoryAfterRestart.observeIsDismissed().first()

        // Then
        assertTrue(isDismissed)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `GIVEN someone observing the dismissal WHEN dismissing THEN the observer follows the change`() = runTest {
        // Given
        val emissions = mutableListOf<Boolean>()
        backgroundScope.launch { repository.observeIsDismissed().collect(emissions::add) }
        runCurrent()

        // When
        repository.dismiss()
        runCurrent()

        // Then
        assertEquals(listOf(false, true), emissions)
    }
}
