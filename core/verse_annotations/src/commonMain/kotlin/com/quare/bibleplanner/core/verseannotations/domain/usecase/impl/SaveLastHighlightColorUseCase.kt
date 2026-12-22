package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.repository.LastHighlightColorRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveLastHighlightColor

internal class SaveLastHighlightColorUseCase(
    private val lastHighlightColorRepository: LastHighlightColorRepository,
) : SaveLastHighlightColor {
    override suspend fun invoke(color: HighlightColor) {
        lastHighlightColorRepository.saveColor(color)
    }
}
