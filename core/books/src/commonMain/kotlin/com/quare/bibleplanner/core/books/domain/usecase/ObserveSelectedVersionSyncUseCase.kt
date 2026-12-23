package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull

/*
 * Why: brings the version picked on another device here. A device with a version of its own downloaded, or on the way,
 * keeps reading in it until the new one finishes downloading, so nobody opens the app to a chapter with no text. The
 * downloads are only watched while the two versions differ, since counting them walks every verse.
 */
internal class ObserveSelectedVersionSyncUseCase(
    private val bibleRepository: BibleRepository,
) : ObserveSelectedVersionSync {
    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun invoke() {
        combine(
            bibleRepository.observeSyncedVersionId(),
            bibleRepository.getSelectedVersionIdFlow(),
        ) { syncedVersionId, selectedVersionId ->
            syncedVersionId to selectedVersionId
        }.flatMapLatest { (syncedVersionId, selectedVersionId) ->
            when {
                // Why: also after a sign-out wiped the row, so the next account can get this device's version.
                syncedVersionId == null -> flow { bibleRepository.seedSyncedVersionId() }

                syncedVersionId.isVersion(selectedVersionId) -> emptyFlow()

                else -> observeReadiness(
                    syncedVersionId = syncedVersionId,
                    selectedVersionId = selectedVersionId,
                )
            }
        }.collect(bibleRepository::applySyncedVersionId)
    }

    private fun observeReadiness(
        syncedVersionId: String,
        selectedVersionId: String,
    ): Flow<String> = bibleRepository
        .getBiblesFlow()
        .mapNotNull { bibles ->
            findReadableVersionId(
                bibles = bibles,
                syncedVersionId = syncedVersionId,
                selectedVersionId = selectedVersionId,
            )
        }

    /*
     * Why: a version this app doesn't list, such as one only a newer app has, is never selected. The id is the list's
     * own, since the texts and the annotations are looked up by it with its exact case.
     */
    private fun findReadableVersionId(
        bibles: List<BibleModel>,
        syncedVersionId: String,
        selectedVersionId: String,
    ): String? {
        val synced = bibles.find { bible -> bible.version.id.isVersion(syncedVersionId) } ?: return null
        val selected = bibles.find { bible -> bible.version.id.isVersion(selectedVersionId) }
        val canReadInSynced = synced.downloadStatus == DownloadStatusModel.Downloaded ||
            selected == null ||
            selected.downloadStatus == DownloadStatusModel.NotStarted
        return synced.version.id.takeIf { canReadInSynced }
    }

    private fun String.isVersion(other: String): Boolean = equals(
        other = other,
        ignoreCase = true,
    )
}
