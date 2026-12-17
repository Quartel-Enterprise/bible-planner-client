package com.quare.bibleplanner.core.provider.billing.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/*
 * Why: kept on this device only; the store applies the change at the renewal on every device anyway. The renewal is
 * kept as an instant and read back in the device's current time zone, as the subscription's dates are, so a trip to
 * another time zone still matches it.
 */
internal class PendingPlanChangeRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val localDateTimeProvider: LocalDateTimeProvider,
) : PendingPlanChangeRepository {
    private val targetPlanKey = stringPreferencesKey("pending_plan_change_target_plan")
    private val fromProductKey = stringPreferencesKey("pending_plan_change_from_product")
    private val effectiveAtKey = longPreferencesKey("pending_plan_change_effective_at")

    override fun observe(): Flow<PendingPlanChange?> = dataStore.data.map { preferences ->
        val targetPlan = preferences[targetPlanKey]?.let { name -> ProPlanType.entries.firstOrNull { it.name == name } }
        val fromProduct = preferences[fromProductKey]
        val effectiveAt = preferences[effectiveAtKey]
        if (targetPlan != null && fromProduct != null && effectiveAt != null) {
            PendingPlanChange(
                targetPlan = targetPlan,
                fromProductIdentifier = fromProduct,
                effectiveDate = localDateTimeProvider.getLocalDateTime(effectiveAt),
            )
        } else {
            null
        }
    }

    override suspend fun save(pendingPlanChange: PendingPlanChange) {
        dataStore.edit { preferences ->
            preferences[targetPlanKey] = pendingPlanChange.targetPlan.name
            preferences[fromProductKey] = pendingPlanChange.fromProductIdentifier
            preferences[effectiveAtKey] = pendingPlanChange.effectiveDate
                .toInstant(TimeZone.currentSystemDefault())
                .toEpochMilliseconds()
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(targetPlanKey)
            preferences.remove(fromProductKey)
            preferences.remove(effectiveAtKey)
        }
    }
}
