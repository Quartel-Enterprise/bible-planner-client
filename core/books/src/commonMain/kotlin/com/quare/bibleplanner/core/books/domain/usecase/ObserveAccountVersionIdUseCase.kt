package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.findVersionToSwitchTo
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal class ObserveAccountVersionIdUseCase(
    private val bibleRepository: BibleRepository,
    private val bibleVersionDao: BibleVersionDao,
) : ObserveAccountVersionId {
    override fun invoke(): Flow<String> = combine(
        bibleRepository.observeSyncedVersionId(),
        bibleRepository.getSelectedVersionIdFlow(),
        bibleVersionDao.getAllVersionsFlow(),
        bibleRepository.observeSyncEnabled(),
    ) { syncedVersionId, selectedVersionId, versions, isSyncEnabled ->
        syncedVersionId?.takeIf { isSyncEnabled }?.let { versionId ->
            versions.findVersionToSwitchTo(
                syncedVersionId = versionId,
                selectedVersionId = selectedVersionId,
            )
        } ?: selectedVersionId
    }.distinctUntilChanged()
}
