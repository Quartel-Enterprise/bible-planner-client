package com.quare.bibleplanner.core.watchlink.data.datasource

import com.quare.bibleplanner.core.provider.supabase.functions.invokeJson
import com.quare.bibleplanner.core.provider.supabase.isUnauthorized
import com.quare.bibleplanner.core.provider.supabase.signInWithTokenHash
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartResponseDto
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

internal class WatchLinkRemoteDataSourceImpl(
    private val functions: Functions,
    private val auth: Auth,
    private val freshSessionRunner: FreshSessionRunner,
    json: Json,
) : WatchLinkRemoteDataSource {
    // Why: the answer leaves the token out while nobody approved the code, instead of writing it as null.
    private val json = Json(json) { explicitNulls = false }

    override suspend fun start(request: WatchLinkStartRequestDto): WatchLinkStartResponseDto = call(
        function = START_FUNCTION,
        request = request,
        requestSerializer = WatchLinkStartRequestDto.serializer(),
        responseSerializer = WatchLinkStartResponseDto.serializer(),
    )

    override suspend fun fetchApproval(request: WatchLinkApproveRequestDto): WatchLinkApproveResponseDto =
        freshSessionRunner.run(
            isUnauthorized = { throwable -> throwable is RestException && throwable.isUnauthorized },
            call = {
                call(
                    function = APPROVE_FUNCTION,
                    request = request,
                    requestSerializer = WatchLinkApproveRequestDto.serializer(),
                    responseSerializer = WatchLinkApproveResponseDto.serializer(),
                )
            },
        )

    override suspend fun fetchExchange(request: WatchLinkExchangeRequestDto): WatchLinkExchangeResponseDto = call(
        function = EXCHANGE_FUNCTION,
        request = request,
        requestSerializer = WatchLinkExchangeRequestDto.serializer(),
        responseSerializer = WatchLinkExchangeResponseDto.serializer(),
    )

    override suspend fun signIn(tokenHash: String) {
        auth.signInWithTokenHash(tokenHash)
    }

    private suspend fun <Request, Response> call(
        function: String,
        request: Request,
        requestSerializer: KSerializer<Request>,
        responseSerializer: KSerializer<Response>,
    ): Response = functions.invokeJson(
        function = function,
        request = request,
        requestSerializer = requestSerializer,
        responseSerializer = responseSerializer,
        json = json,
    )

    private companion object {
        const val START_FUNCTION = "watch-link-start"
        const val APPROVE_FUNCTION = "watch-link-approve"
        const val EXCHANGE_FUNCTION = "watch-link-exchange"
    }
}
