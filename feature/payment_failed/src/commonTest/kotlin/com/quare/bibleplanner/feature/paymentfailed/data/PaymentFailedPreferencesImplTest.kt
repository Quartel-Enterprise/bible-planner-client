package com.quare.bibleplanner.feature.paymentfailed.data

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class PaymentFailedPreferencesImplTest {
    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var preferences: PaymentFailedPreferencesImpl

    @BeforeTest
    fun setUp() {
        dataStore = FakePreferencesDataStore(emptyPreferences())
        preferences = PaymentFailedPreferencesImpl(dataStore)
    }

    @Test
    fun `GIVEN no failure noticed WHEN reading the noticed failure THEN returns null`() = runTest {
        // When
        val timestamp = preferences.getNoticedFailureTimestamp()

        // Then
        assertNull(timestamp)
    }

    @Test
    fun `GIVEN a failure noticed in a previous launch WHEN reading it in the next one THEN returns its timestamp`() =
        runTest {
            // Given
            preferences.setNoticedFailureTimestamp(FIRST_FAILURE)
            val nextLaunchPreferences = PaymentFailedPreferencesImpl(dataStore)

            // When
            val timestamp = nextLaunchPreferences.getNoticedFailureTimestamp()

            // Then
            assertEquals(
                expected = FIRST_FAILURE,
                actual = timestamp,
            )
        }

    @Test
    fun `GIVEN a noticed failure WHEN noticing a later one THEN keeps the later one`() = runTest {
        // Given
        preferences.setNoticedFailureTimestamp(FIRST_FAILURE)

        // When
        preferences.setNoticedFailureTimestamp(LATER_FAILURE)

        // Then
        assertEquals(
            expected = LATER_FAILURE,
            actual = preferences.getNoticedFailureTimestamp(),
        )
    }

    private companion object {
        const val FIRST_FAILURE = 1_800_000_000_000L
        const val LATER_FAILURE = 1_810_000_000_000L
    }
}
