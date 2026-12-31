package com.quare.bibleplanner.core.covers.data.repository

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.covers.domain.usecase.impl.ObserveCoverAnimationsEnabledUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.SetCoverAnimationsEnabledUseCase
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class CoverSettingsRepositoryImplTest {
    private lateinit var observeAnimationsEnabled: ObserveCoverAnimationsEnabledUseCase
    private lateinit var setAnimationsEnabled: SetCoverAnimationsEnabledUseCase

    @BeforeTest
    fun setUp() {
        val repository = CoverSettingsRepositoryImpl(FakePreferencesDataStore(emptyPreferences()))
        observeAnimationsEnabled = ObserveCoverAnimationsEnabledUseCase(repository)
        setAnimationsEnabled = SetCoverAnimationsEnabledUseCase(repository)
    }

    @Test
    fun `GIVEN a switch never touched WHEN observing the animations THEN they are on`() = runTest {
        // When
        val isEnabled = observeAnimationsEnabled().first()

        // Then
        assertTrue(isEnabled)
    }

    @Test
    fun `GIVEN animations on WHEN turning them off THEN they are off`() = runTest {
        // When
        setAnimationsEnabled(false)

        // Then
        assertFalse(observeAnimationsEnabled().first())
    }

    @Test
    fun `GIVEN animations off WHEN turning them on THEN they are on`() = runTest {
        // Given
        setAnimationsEnabled(false)

        // When
        setAnimationsEnabled(true)

        // Then
        assertTrue(observeAnimationsEnabled().first())
    }
}
