package com.quare.bibleplanner.feature.testertools.data.datasource

import com.quare.bibleplanner.core.provider.supabase.functions.invokeJson
import com.quare.bibleplanner.core.provider.supabase.isUnauthorized
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsRequestDto
import com.quare.bibleplanner.feature.testertools.data.dto.TesterActionsResponseDto
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import kotlinx.serialization.json.Json

internal class TesterActionsRemoteDataSourceImpl(
    private val functions: Functions,
    private val freshSessionRunner: FreshSessionRunner,
    private val json: Json,
) : TesterActionsRemoteDataSource {
    override suspend fun run(request: TesterActionsRequestDto): TesterActionsResponseDto = freshSessionRunner.run(
        isUnauthorized = { throwable -> throwable is RestException && throwable.isUnauthorized },
        call = {
            functions.invokeJson(
                function = FUNCTION_NAME,
                request = request,
                requestSerializer = TesterActionsRequestDto.serializer(),
                responseSerializer = TesterActionsResponseDto.serializer(),
                json = json,
            )
        },
    )

    private companion object {
        const val FUNCTION_NAME = "tester-actions"
    }
}
