package com.quare.bibleplanner.core.provider.billing.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class PendingPlanChangeRepositoryImplTest {
    private val effectiveAt = 1_800_007_200_000L
    private val pendingPlanChange = PendingPlanChange(
        targetPlan = ProPlanType.ANNUAL,
        fromProductIdentifier = MONTHLY_PRODUCT,
        effectiveTimestamp = effectiveAt,
    )

    private lateinit var repository: PendingPlanChangeRepositoryImpl
    private lateinit var dataStore: FakePreferencesDataStore

    @Test
    fun `GIVEN nothing saved WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(stored = emptyPreferences())

        // When
        val pending = repository.observe().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN a saved change WHEN observing THEN emits it`() = runTest {
        // Given
        prepareScenario(stored = emptyPreferences())
        repository.save(pendingPlanChange)

        // When
        val pending = repository.observe().first()

        // Then
        assertEquals(
            expected = pendingPlanChange,
            actual = pending,
        )
    }

    @Test
    fun `GIVEN a change saved over another WHEN observing THEN emits the latest`() = runTest {
        // Given
        prepareScenario(stored = emptyPreferences())
        val latest = PendingPlanChange(
            targetPlan = ProPlanType.MONTHLY,
            fromProductIdentifier = ANNUAL_PRODUCT,
            effectiveTimestamp = 1_811_838_615_000L,
        )
        repository.save(pendingPlanChange)
        repository.save(latest)

        // When
        val pending = repository.observe().first()

        // Then
        assertEquals(
            expected = latest,
            actual = pending,
        )
    }

    @Test
    fun `GIVEN a saved change WHEN clearing THEN emits null`() = runTest {
        // Given
        prepareScenario(stored = emptyPreferences())
        repository.save(pendingPlanChange)

        // When
        repository.clear()

        // Then
        assertNull(repository.observe().first())
    }

    @Test
    fun `GIVEN a stored change WHEN observing THEN emits its renewal as it was stored`() = runTest {
        // Given
        prepareScenario(stored = createStored(targetPlan = ProPlanType.ANNUAL.name))

        // When
        val pending = repository.observe().first()

        // Then
        assertEquals(
            expected = effectiveAt,
            actual = pending?.effectiveTimestamp,
        )
    }

    @Test
    fun `GIVEN a stored change WHEN saving it back THEN keeps its renewal instant`() = runTest {
        // Given
        prepareScenario(stored = createStored(targetPlan = ProPlanType.ANNUAL.name))
        val pending = checkNotNull(repository.observe().first())

        // When
        repository.save(pending)

        // Then
        assertEquals(
            expected = effectiveAt,
            actual = dataStore.data.first()[longPreferencesKey(EFFECTIVE_AT_KEY)],
        )
    }

    @Test
    fun `GIVEN a stored target that is not a plan WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(stored = createStored(targetPlan = "WEEKLY"))

        // When
        val pending = repository.observe().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN a stored change without its product WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            stored = preferencesOf(
                stringPreferencesKey(TARGET_PLAN_KEY) to ProPlanType.ANNUAL.name,
                longPreferencesKey(EFFECTIVE_AT_KEY) to effectiveAt,
            ),
        )

        // When
        val pending = repository.observe().first()

        // Then
        assertNull(pending)
    }

    private fun createStored(targetPlan: String): Preferences = emptyPreferences().toMutablePreferences().apply {
        this[stringPreferencesKey(TARGET_PLAN_KEY)] = targetPlan
        this[stringPreferencesKey(FROM_PRODUCT_KEY)] = MONTHLY_PRODUCT
        this[longPreferencesKey(EFFECTIVE_AT_KEY)] = effectiveAt
    }

    private fun prepareScenario(stored: Preferences) {
        dataStore = FakePreferencesDataStore(initial = stored)
        repository = PendingPlanChangeRepositoryImpl(dataStore = dataStore)
    }

    private companion object {
        const val MONTHLY_PRODUCT = "com.quare.bibleplanner.premium.monthly"
        const val ANNUAL_PRODUCT = "com.quare.bibleplanner.premium.annual"
        const val TARGET_PLAN_KEY = "pending_plan_change_target_plan"
        const val FROM_PRODUCT_KEY = "pending_plan_change_from_product"
        const val EFFECTIVE_AT_KEY = "pending_plan_change_effective_at"
    }
}
