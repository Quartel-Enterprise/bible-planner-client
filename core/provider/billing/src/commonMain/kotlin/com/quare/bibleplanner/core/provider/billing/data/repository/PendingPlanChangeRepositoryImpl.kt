package com.quare.bibleplanner.core.provider.billing.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime

// Why: kept on this device only; the store applies the change at the renewal on every device anyway.
internal class PendingPlanChangeRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : PendingPlanChangeRepository {
    private val targetPlanKey = stringPreferencesKey("pending_plan_change_target_plan")
    private val fromProductKey = stringPreferencesKey("pending_plan_change_from_product")
    private val effectiveDateKey = stringPreferencesKey("pending_plan_change_effective_date")

    override fun observe(): Flow<PendingPlanChange?> = dataStore.data.map { preferences ->
        val targetPlan = preferences[targetPlanKey]?.let { name -> ProPlanType.entries.firstOrNull { it.name == name } }
        val fromProduct = preferences[fromProductKey]
        // Why: a value another version wrote in a shape this one can't read counts as no change, not a crash.
        val effectiveDate = preferences[effectiveDateKey]?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
        if (targetPlan != null && fromProduct != null && effectiveDate != null) {
            PendingPlanChange(
                targetPlan = targetPlan,
                fromProductIdentifier = fromProduct,
                effectiveDate = effectiveDate,
            )
        } else {
            null
        }
    }

    override suspend fun save(pendingPlanChange: PendingPlanChange) {
        dataStore.edit { preferences ->
            preferences[targetPlanKey] = pendingPlanChange.targetPlan.name
            preferences[fromProductKey] = pendingPlanChange.fromProductIdentifier
            preferences[effectiveDateKey] = pendingPlanChange.effectiveDate.toString()
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(targetPlanKey)
            preferences.remove(fromProductKey)
            preferences.remove(effectiveDateKey)
        }
    }
}
