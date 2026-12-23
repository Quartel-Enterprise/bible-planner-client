package com.quare.bibleplanner.core.books.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.findVersionToSwitchTo
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull

/*
 * Why: brings the version picked on another device here. A device with a version of its own downloaded, or on the way,
 * keeps reading in it until the new one finishes downloading, so nobody opens the app to a chapter with no text. It
 * watches the version rows, not the Bibles list, because a wait can last for good and that list counts every verse.
 */
internal class ObserveSelectedVersionSyncUseCase(
    private val bibleRepository: BibleRepository,
    private val bibleVersionDao: BibleVersionDao,
) : ObserveSelectedVersionSync {
    // Why: the app's start launches every sync together, and a failure thrown here would end the others.
    override suspend fun invoke() {
        suspendRunCatching { keepInSync() }
            .onFailure { throwable -> Logger.e(throwable) { "The selected Bible version stopped syncing" } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun keepInSync() {
        combine(
            bibleRepository.observeSyncedVersionId(),
            bibleRepository.getSelectedVersionIdFlow(),
        ) { syncedVersionId, selectedVersionId ->
            syncedVersionId to selectedVersionId
        }.flatMapLatest { (syncedVersionId, selectedVersionId) ->
            when {
                // Why: also after a sign-out wiped the row, so the next account can get this device's version.
                syncedVersionId == null -> flow { bibleRepository.seedSyncedVersionId() }

                syncedVersionId.equals(
                    other = selectedVersionId,
                    ignoreCase = true,
                ) -> emptyFlow()

                else -> bibleVersionDao.getAllVersionsFlow().mapNotNull { versions: List<BibleVersionEntity> ->
                    versions.findVersionToSwitchTo(
                        syncedVersionId = syncedVersionId,
                        selectedVersionId = selectedVersionId,
                    )
                }
            }
        }.collect(bibleRepository::applySyncedVersionId)
    }
}
