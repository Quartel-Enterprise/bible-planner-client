package com.quare.bibleplanner.core.verseannotations.domain.repository

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor

// Why: kept on this device alone, as a pen left on a desk; the highlights themselves are what syncs.
interface LastHighlightColorRepository {
    suspend fun loadColor(): HighlightColor?

    suspend fun saveColor(color: HighlightColor)
}
