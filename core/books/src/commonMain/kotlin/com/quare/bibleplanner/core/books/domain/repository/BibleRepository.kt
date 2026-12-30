package com.quare.bibleplanner.core.books.domain.repository

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import kotlinx.coroutines.flow.Flow

interface BibleRepository {
    fun getBiblesFlow(): Flow<List<BibleModel>>

    fun getSelectedVersionIdFlow(): Flow<String>

    // Why: true only when this device's version or the account's changed, since picking the same one is not a change.
    suspend fun updateSelectedVersionId(id: String): Boolean

    /*
     * Why: the account's version, null until there is one. It differs from the selected one while this device has not
     * downloaded what another device picked, and stays behind for as long as the sync is off.
     */
    fun observeSyncedVersionId(): Flow<String?>

    // Why: on this device only, so a version that came from the account is not pushed back to it.
    suspend fun applySyncedVersionId(id: String)

    /*
     * Why: offers the version picked on this device to an account that has none yet, and never replaces the account's.
     * The language's default is not a pick, so it stays on this device.
     */
    suspend fun seedSyncedVersionId()

    // Why: the account's choice, not this device's: on, a pick on any device reaches the others; off, each keeps its own.
    fun observeSyncEnabled(): Flow<Boolean>

    // Why: turned on, the version picked on this device becomes the account's. The language's default is not a pick.
    suspend fun setSyncEnabled(isEnabled: Boolean)

    // Why: only this device's, so it goes back to the language's default. The account's is cleared with the synced data.
    suspend fun clearSelectedVersionId()
}
