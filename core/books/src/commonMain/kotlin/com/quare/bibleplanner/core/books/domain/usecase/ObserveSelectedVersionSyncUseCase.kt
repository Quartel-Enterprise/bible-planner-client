package com.quare.bibleplanner.core.books.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.findVersionToSwitchTo
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: brings the version picked on another device here. A device with a version of its own downloaded, or on the way,
 * keeps reading in it until the new one finishes downloading, so nobody opens the app to a chapter with no text. It
 * watches the version rows, not the Bibles list, because a wait can last for good and that list counts every verse.
 */
internal class ObserveSelectedVersionSyncUseCase(
    private val bibleRepository: BibleRepository,
    private val bibleVersionDao: BibleVersionDao,
) : ObserveSelectedVersionSync {
    /*
     * Why: another device turning the sync on changes two rows, the switch and the version, and realtime sends each on its
     * own. Following the switch at once would leave this device in the account's old version. A whole pull has no such
     * gap, since it is applied in one transaction.
     */
    private val rowsSettleTime: Duration = 1.seconds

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
            bibleRepository.observeSyncEnabled(),
            ::Triple,
        ).flatMapLatest { (syncedVersionId, selectedVersionId, isSyncEnabled) ->
            when {
                // Why: each device keeps the version picked on it.
                !isSyncEnabled -> emptyFlow()

                // Why: also after a sign-out wiped the row, so the next account can get this device's version.
                syncedVersionId == null -> flow { bibleRepository.seedSyncedVersionId() }

                syncedVersionId.equals(
                    other = selectedVersionId,
                    ignoreCase = true,
                ) -> emptyFlow()

                else ->
                    bibleVersionDao
                        .getAllVersionsFlow()
                        .onStart { delay(rowsSettleTime) }
                        .mapNotNull { versions: List<BibleVersionEntity> ->
                            versions.findVersionToSwitchTo(
                                syncedVersionId = syncedVersionId,
                                selectedVersionId = selectedVersionId,
                            )
                        }
            }
        }.collect(bibleRepository::applySyncedVersionId)
    }
}
