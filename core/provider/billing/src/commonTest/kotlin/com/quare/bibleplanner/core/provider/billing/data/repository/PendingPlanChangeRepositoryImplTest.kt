package com.quare.bibleplanner.core.provider.billing.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.date.getSystemTimeZone
import com.quare.bibleplanner.core.date.getTimeZone
import com.quare.bibleplanner.core.date.toTimestampIn
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

internal class PendingPlanChangeRepositoryImplTest {
    private val effectiveDate = LocalDateTime.parse("2027-01-15T10:00")
    private val effectiveAt = effectiveDate.toTimestampIn(getSystemTimeZone())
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
            effectiveDate = LocalDateTime.parse("2027-06-01T08:30:15"),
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
    fun `GIVEN a change saved before a trip to another time zone WHEN observing THEN reads its renewal there`() =
        runTest {
            // Given
            val otherZone = getTimeZone("Asia/Tokyo")
            prepareScenario(
                stored = createStored(targetPlan = ProPlanType.ANNUAL.name),
                localDateTimeProvider = { timestamp ->
                    Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(otherZone)
                },
            )

            // When
            val pending = repository.observe().first()

            // Then
            assertEquals(
                expected = Instant.fromEpochMilliseconds(effectiveAt).toLocalDateTime(otherZone),
                actual = pending?.effectiveDate,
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

    private fun prepareScenario(
        stored: Preferences,
        localDateTimeProvider: LocalDateTimeProvider = LocalDateTimeProvider { timestamp ->
            Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(getSystemTimeZone())
        },
    ) {
        repository = PendingPlanChangeRepositoryImpl(
            dataStore = FakePreferencesDataStore(initial = stored),
            localDateTimeProvider = localDateTimeProvider,
        )
    }

    private companion object {
        const val MONTHLY_PRODUCT = "com.quare.bibleplanner.premium.monthly"
        const val ANNUAL_PRODUCT = "com.quare.bibleplanner.premium.annual"
        const val TARGET_PLAN_KEY = "pending_plan_change_target_plan"
        const val FROM_PRODUCT_KEY = "pending_plan_change_from_product"
        const val EFFECTIVE_AT_KEY = "pending_plan_change_effective_at"
    }
}
