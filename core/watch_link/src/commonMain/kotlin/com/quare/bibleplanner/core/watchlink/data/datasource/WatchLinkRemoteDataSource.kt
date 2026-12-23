package com.quare.bibleplanner.core.watchlink.data.datasource

import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartResponseDto

internal interface WatchLinkRemoteDataSource {
    suspend fun start(request: WatchLinkStartRequestDto): WatchLinkStartResponseDto

    suspend fun fetchApproval(request: WatchLinkApproveRequestDto): WatchLinkApproveResponseDto

    suspend fun fetchExchange(request: WatchLinkExchangeRequestDto): WatchLinkExchangeResponseDto

    suspend fun signIn(tokenHash: String)
}
