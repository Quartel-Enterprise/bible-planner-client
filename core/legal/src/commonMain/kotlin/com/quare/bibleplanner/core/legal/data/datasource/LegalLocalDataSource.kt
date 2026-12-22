package com.quare.bibleplanner.core.legal.data.datasource

import com.quare.bibleplanner.core.legal.data.dto.SavedLegalTextDto
import com.quare.bibleplanner.core.legal.data.model.LegalTextKey
import kotlinx.coroutines.flow.Flow

internal interface LegalLocalDataSource {
    // Why: the text last saved under that key, null while none was.
    fun observeText(key: LegalTextKey): Flow<SavedLegalTextDto?>

    suspend fun getText(key: LegalTextKey): SavedLegalTextDto?

    suspend fun saveText(
        key: LegalTextKey,
        text: SavedLegalTextDto,
    )
}
