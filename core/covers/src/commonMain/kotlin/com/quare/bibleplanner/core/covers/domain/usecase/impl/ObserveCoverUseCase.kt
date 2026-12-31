package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCover
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

internal class ObserveCoverUseCase(
    private val repository: CoverRepository,
) : ObserveCover {
    override fun invoke(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<CoverAnimation?> = repository.observeCover(
        bookId = bookId,
        kind = kind,
    )
}
