package com.quare.bibleplanner.feature.paymentfailed.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import com.quare.bibleplanner.core.datastore.read
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.feature.paymentfailed.domain.PaymentFailedPreferences

internal class PaymentFailedPreferencesImpl(
    private val dataStore: DataStore<Preferences>,
) : PaymentFailedPreferences {
    private val noticedFailureKey = longPreferencesKey("payment_failed_noticed_at")

    override suspend fun getNoticedFailureTimestamp(): Long? = dataStore.read(noticedFailureKey)

    override suspend fun setNoticedFailureTimestamp(timestamp: Long) {
        dataStore.write(
            key = noticedFailureKey,
            value = timestamp,
        )
    }
}
