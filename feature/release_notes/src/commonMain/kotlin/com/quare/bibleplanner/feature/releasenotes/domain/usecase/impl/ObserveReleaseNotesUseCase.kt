package com.quare.bibleplanner.feature.releasenotes.domain.usecase.impl

import com.quare.bibleplanner.core.utils.version.VersionComparator
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.domain.repository.ReleaseNotesRepository
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.ObserveReleaseNotes
import com.quare.bibleplanner.feature.releasenotes.domain.utils.PlatformVersionsFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ObserveReleaseNotesUseCase(
    private val releaseNotesRepository: ReleaseNotesRepository,
    private val platformVersionsFilter: PlatformVersionsFilter,
) : ObserveReleaseNotes {
    override fun invoke(): Flow<List<ReleaseNoteModel>> = releaseNotesRepository
        .observeReleaseNotes()
        .map { notes ->
            platformVersionsFilter.filter(notes).sortedWith(
                compareByDescending(
                    comparator = VersionComparator,
                    selector = ReleaseNoteModel::version,
                ),
            )
        }
}
