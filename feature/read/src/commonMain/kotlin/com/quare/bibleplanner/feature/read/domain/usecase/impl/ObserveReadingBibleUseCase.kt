package com.quare.bibleplanner.feature.read.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.books.domain.repository.DeletedVersionRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.feature.read.domain.model.ReadingBibleModel
import com.quare.bibleplanner.feature.read.domain.usecase.IsFirstReadingDownloadAutomatic
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveReadingBible
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/*
 * Why: the first reading's download is only for who never downloaded a version. Who paused or stopped one still has it
 * in progress, and who deleted one is remembered, so neither gets a download they didn't ask for.
 */
internal class ObserveReadingBibleUseCase(
    private val isFirstReadingDownloadAutomatic: IsFirstReadingDownloadAutomatic,
    private val bibleRepository: BibleRepository,
    private val deletedVersionRepository: DeletedVersionRepository,
) : ObserveReadingBible {
    override fun invoke(): Flow<ReadingBibleModel> = combine(
        bibleRepository.getBiblesFlow(),
        deletedVersionRepository.observeHasDeletedVersion(),
    ) { bibles, hasDeletedVersion ->
        val selectedBible = bibles.find { bible -> bible.isSelected }
        ReadingBibleModel(
            bible = selectedBible,
            isFirstReadingDownload = isFirstReadingDownloadAutomatic() &&
                !hasDeletedVersion &&
                selectedBible != null &&
                bibles.all { bible -> bible.downloadStatus == DownloadStatusModel.NotStarted },
            readableVersionId = bibles.findReadableVersionIdOrNull(selectedBible),
        )
    }

    private fun List<BibleModel>.findReadableVersionIdOrNull(selectedBible: BibleModel?): String? {
        val readable = filter { bible -> !bible.isSelected && bible.downloadStatus == DownloadStatusModel.Downloaded }
        val preferred = readable.firstOrNull { bible -> bible.version.language == selectedBible?.version?.language }
        return (preferred ?: readable.firstOrNull())?.version?.id
    }
}
