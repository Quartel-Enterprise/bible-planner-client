package com.quare.bibleplanner.feature.bibleversion.fake

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf

internal class NeverLoadingBibleRepository : BibleRepository {
    private val bibles = MutableSharedFlow<List<BibleModel>>()

    override fun getBiblesFlow(): Flow<List<BibleModel>> = bibles

    override fun getSelectedVersionIdFlow(): Flow<String> = error("Unexpected call")

    override suspend fun updateSelectedVersionId(id: String) = error("Unexpected call")

    override fun observeSyncedVersionId(): Flow<String?> = error("Unexpected call")

    override suspend fun applySyncedVersionId(id: String) = error("Unexpected call")

    override suspend fun seedSyncedVersionId() = error("Unexpected call")

    override fun observeSyncEnabled(): Flow<Boolean> = flowOf(true)

    override fun observeFollowedVersionId(): Flow<String?> = error("Unexpected call")

    override suspend fun updateSyncEnabled(isEnabled: Boolean) = error("Unexpected call")

    override suspend fun clearSelectedVersionId() = error("Unexpected call")
}
