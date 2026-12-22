package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor

// Why: the color the stylus paints with, always one the user may use.
fun interface LoadLastHighlightColor {
    suspend operator fun invoke(): HighlightColor
}
