package com.quare.bibleplanner.core.provider.billing.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class PendingPlanChangeRepositoryImplTest {
    private val effectiveDate = LocalDateTime.parse("2027-01-15T10:00")
    private val pendingPlanChange = PendingPlanChange(
        targetPlan = ProPlanType.ANNUAL,
        fromProductIdentifier = MONTHLY_PRODUCT,
        effectiveDate = effectiveDate,
    )

    private lateinit var repository: PendingPlanChangeRepositoryImpl

    @Test
    fun `GIVEN nothing saved WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(stored = emptyPreferences())

        // When
        val observed = repository.observe().first()

        // Then
        assertNull(observed)
    }

    @Test
    fun `GIVEN a saved change WHEN observing THEN emits it`() = runTest {
        // Given
        prepareScenario(stored = emptyPreferences())
        repository.save(pendingPlanChange)

        // When
        val observed = repository.observe().first()

        // Then
        assertEquals(
            expected = pendingPlanChange,
            actual = observed,
        )
    }

    @Test
    fun `GIVEN a change saved over another WHEN observing THEN emits the latest`() = runTest {
        // Given
        prepareScenario(stored = emptyPreferences())
        val latest = PendingPlanChange(
            targetPlan = ProPlanType.MONTHLY,
            fromProductIdentifier = ANNUAL_PRODUCT,
            effectiveDate = LocalDateTime.parse("2027-06-01T08:30:15"),
        )
        repository.save(pendingPlanChange)
        repository.save(latest)

        // When
        val observed = repository.observe().first()

        // Then
        assertEquals(
            expected = latest,
            actual = observed,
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
    fun `GIVEN a stored target that is not a plan WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            stored = storedChange(
                targetPlan = "WEEKLY",
                effectiveDate = effectiveDate.toString(),
            ),
        )

        // When
        val observed = repository.observe().first()

        // Then
        assertNull(observed)
    }

    @Test
    fun `GIVEN a stored date that does not parse WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            stored = storedChange(
                targetPlan = ProPlanType.ANNUAL.name,
                effectiveDate = "15/01/2027",
            ),
        )

        // When
        val observed = repository.observe().first()

        // Then
        assertNull(observed)
    }

    @Test
    fun `GIVEN a stored change without its product WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            stored = preferencesOf(
                stringPreferencesKey(TARGET_PLAN_KEY) to ProPlanType.ANNUAL.name,
                stringPreferencesKey(EFFECTIVE_DATE_KEY) to effectiveDate.toString(),
            ),
        )

        // When
        val observed = repository.observe().first()

        // Then
        assertNull(observed)
    }

    private fun storedChange(
        targetPlan: String,
        effectiveDate: String,
    ): Preferences = preferencesOf(
        pairs = arrayOf(
            stringPreferencesKey(TARGET_PLAN_KEY) to targetPlan,
            stringPreferencesKey(FROM_PRODUCT_KEY) to MONTHLY_PRODUCT,
            stringPreferencesKey(EFFECTIVE_DATE_KEY) to effectiveDate,
        ),
    )

    private fun prepareScenario(stored: Preferences) {
        repository = PendingPlanChangeRepositoryImpl(dataStore = FakePreferencesDataStore(initial = stored))
    }

    private companion object {
        const val MONTHLY_PRODUCT = "com.quare.bibleplanner.premium.monthly"
        const val ANNUAL_PRODUCT = "com.quare.bibleplanner.premium.annual"
        const val TARGET_PLAN_KEY = "pending_plan_change_target_plan"
        const val FROM_PRODUCT_KEY = "pending_plan_change_from_product"
        const val EFFECTIVE_DATE_KEY = "pending_plan_change_effective_date"
    }
}
