package com.quare.bibleplanner.feature.read.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.books.domain.repository.DeletedVersionRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.feature.read.domain.usecase.IsFirstReadingDownloadAutomatic
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveFirstReadingDownload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/*
 * Why: only for who never downloaded a version. Who paused or stopped a download still has it in progress, and who
 * deleted one is remembered, so neither gets a download they didn't ask for.
 */
internal class ObserveFirstReadingDownloadUseCase(
    private val isFirstReadingDownloadAutomatic: IsFirstReadingDownloadAutomatic,
    private val bibleRepository: BibleRepository,
    private val deletedVersionRepository: DeletedVersionRepository,
) : ObserveFirstReadingDownload {
    override fun invoke(): Flow<Boolean> {
        if (!isFirstReadingDownloadAutomatic()) return flowOf(false)
        return combine(
            bibleRepository.getBiblesFlow(),
            deletedVersionRepository.observeHasDeletedVersion(),
        ) { bibles, hasDeletedVersion ->
            !hasDeletedVersion &&
                bibles.any { bible -> bible.isSelected } &&
                bibles.all { bible -> bible.downloadStatus == DownloadStatusModel.NotStarted }
        }.distinctUntilChanged()
    }
}
