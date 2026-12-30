package com.quare.bibleplanner.core.books.testing

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

class FakeBibleRepository(
    bibles: List<BibleModel>,
    selectedVersionId: String,
) : BibleRepository {
    val bibles = MutableStateFlow(bibles)
    private val defaultVersionId = selectedVersionId
    val selectedVersionId = MutableStateFlow(selectedVersionId)
    val syncedVersionId = MutableStateFlow<String?>(null)
    val isSyncEnabled = MutableStateFlow(true)
    val selectedVersionIds = mutableListOf<String>()
    val appliedVersionIds = mutableListOf<String>()
    var syncedVersionSeeds = 0
        private set

    override fun getBiblesFlow(): Flow<List<BibleModel>> = bibles

    override fun getSelectedVersionIdFlow(): Flow<String> = selectedVersionId

    override suspend fun updateSelectedVersionId(id: String): Boolean {
        val isChange = selectedVersionId.value != id || (syncedVersionId.value ?: id) != id
        selectedVersionIds += id
        selectedVersionId.value = id
        return isChange
    }

    override fun observeSyncedVersionId(): Flow<String?> = syncedVersionId

    override suspend fun applySyncedVersionId(id: String) {
        appliedVersionIds += id
        selectedVersionId.value = id
    }

    override suspend fun seedSyncedVersionId() {
        syncedVersionSeeds += 1
    }

    override fun observeSyncEnabled(): Flow<Boolean> = isSyncEnabled

    override fun observeFollowedVersionId(): Flow<String?> = combine(
        syncedVersionId,
        isSyncEnabled,
    ) { versionId, isEnabled -> versionId.takeIf { isEnabled } }

    override suspend fun updateSyncEnabled(isEnabled: Boolean): Boolean {
        val isChange = isSyncEnabled.value != isEnabled
        isSyncEnabled.value = isEnabled
        return isChange
    }

    override suspend fun clearSelectedVersionId() {
        selectedVersionId.value = defaultVersionId
    }
}
