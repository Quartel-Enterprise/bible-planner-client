package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.SelectedBibleTextSourceModel
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/*
 * Why: emits when the selected version changes, finishes downloading or is deleted, the three moments verse texts
 * read before stop matching what the version has.
 */
class ObserveSelectedBibleTextSourceUseCase(
    private val bibleRepository: BibleRepository,
) : ObserveSelectedBibleTextSource {
    override fun invoke(): Flow<SelectedBibleTextSourceModel> = combine(
        bibleRepository.getSelectedVersionIdFlow(),
        bibleRepository.getBiblesFlow(),
    ) { versionId, bibles ->
        SelectedBibleTextSourceModel(
            versionId = versionId,
            isDownloaded = bibles.find { it.version.id == versionId }?.downloadStatus == DownloadStatusModel.Downloaded,
        )
    }.distinctUntilChanged()
}
