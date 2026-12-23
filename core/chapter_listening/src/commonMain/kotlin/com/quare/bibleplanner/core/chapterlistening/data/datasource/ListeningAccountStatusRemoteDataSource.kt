package com.quare.bibleplanner.core.chapterlistening.data.datasource

import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusRequestDto

internal fun interface ListeningAccountStatusRemoteDataSource {
    suspend fun fetchStatus(request: ListeningAccountStatusRequestDto): ListeningAccountStatusDto
}
