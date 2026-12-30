package com.quare.bibleplanner.feature.read.domain.usecase.impl

import com.quare.bibleplanner.feature.read.domain.model.ReadingBibleModel
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveFirstReadingDownload
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveReadingBible
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ObserveFirstReadingDownloadUseCase(
    private val observeReadingBible: ObserveReadingBible,
) : ObserveFirstReadingDownload {
    override fun invoke(): Flow<Boolean> = observeReadingBible()
        .map(ReadingBibleModel::isFirstReadingDownload)
        .distinctUntilChanged()
}
