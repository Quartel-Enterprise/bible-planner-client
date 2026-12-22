package com.quare.bibleplanner.core.legal.data.datasource

import com.quare.bibleplanner.core.legal.data.model.LegalRemoteAnswer
import com.quare.bibleplanner.core.legal.data.model.LegalTextKey

internal fun interface LegalRemoteDataSource {
    /*
     * Why: with the ETag of the text the device holds, an unchanged text answers Unchanged without its body. Throws
     * offline.
     */
    suspend fun fetchMarkdown(
        key: LegalTextKey,
        etag: String?,
    ): LegalRemoteAnswer
}
