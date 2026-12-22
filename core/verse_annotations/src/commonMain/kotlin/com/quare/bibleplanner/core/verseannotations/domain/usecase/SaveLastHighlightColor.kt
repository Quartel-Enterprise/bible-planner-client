package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor

fun interface SaveLastHighlightColor {
    suspend operator fun invoke(color: HighlightColor)
}
