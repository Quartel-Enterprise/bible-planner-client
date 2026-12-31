package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCover
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

internal class ObserveCoverUseCase(
    private val observeCoversEnabled: ObserveCoversEnabled,
    private val repository: CoverRepository,
) : ObserveCover {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<CoverAnimation?> = observeCoversEnabled().flatMapLatest { isEnabled ->
        if (isEnabled) {
            repository.observeCover(
                bookId = bookId,
                kind = kind,
            )
        } else {
            flowOf(null)
        }
    }
}
