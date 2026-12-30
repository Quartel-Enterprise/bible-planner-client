package com.quare.bibleplanner.feature.testertools.data.datasource

import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsRequestDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsResponseDto

internal fun interface TesterActionsRemoteDataSource {
    suspend fun run(request: TesterActionsRequestDto): TesterActionsResponseDto
}
