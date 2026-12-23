package com.quare.bibleplanner.core.watchlink.data.repository

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.devices.domain.usecase.GetCurrentDevice
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watchlink.data.datasource.WatchLinkRemoteDataSource
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkApproveRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkExchangeResponseDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartRequestDto
import com.quare.bibleplanner.core.watchlink.data.dto.WatchLinkStartResponseDto
import com.quare.bibleplanner.core.watchlink.data.mapper.WatchLinkFailureMapper
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPollResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkSignInResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult
import com.quare.bibleplanner.core.watchlink.domain.repository.WatchLinkRepository
import kotlin.time.Duration.Companion.seconds

internal class WatchLinkRepositoryImpl(
    private val remoteDataSource: WatchLinkRemoteDataSource,
    private val getCurrentDevice: GetCurrentDevice,
    private val failureMapper: WatchLinkFailureMapper,
) : WatchLinkRepository {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun start(): WatchLinkStartResult = suspendRunCatching {
        val device = getCurrentDevice()
        remoteDataSource
            .start(
                WatchLinkStartRequestDto(
                    deviceName = device.name,
                    platform = device.platform,
                ),
            ).toDomain()
    }.fold(
        onSuccess = WatchLinkStartResult::Started,
        onFailure = { throwable ->
            if (failureMapper.isNoConnection(throwable)) {
                WatchLinkStartResult.NoConnection
            } else {
                logger.e(throwable) { "Could not start a watch link" }
                WatchLinkStartResult.Failed
            }
        },
    )

    override suspend fun fetchPollResult(pollToken: String): WatchLinkPollResult = suspendRunCatching {
        remoteDataSource.fetchExchange(WatchLinkExchangeRequestDto(pollToken))
    }.fold(
        onSuccess = { response -> response.toDomain() },
        onFailure = { throwable ->
            if (failureMapper.isLinkExpired(throwable)) {
                WatchLinkPollResult.Expired
            } else {
                // Why: a watch left offline polls for minutes, and each try would say the same.
                if (!failureMapper.isNoConnection(throwable)) {
                    logger.w(throwable) { "Could not check the watch link" }
                }
                WatchLinkPollResult.Failed
            }
        },
    )

    override suspend fun signIn(tokenHash: String): WatchLinkSignInResult = suspendRunCatching {
        remoteDataSource.signIn(tokenHash)
    }.fold(
        onSuccess = { WatchLinkSignInResult.SIGNED_IN },
        onFailure = { throwable ->
            if (failureMapper.isSignInRefused(throwable)) {
                logger.e(throwable) { "The server refused to sign the watch in" }
                WatchLinkSignInResult.REFUSED
            } else {
                logger.w(throwable) { "Could not sign the watch in yet" }
                WatchLinkSignInResult.UNAVAILABLE
            }
        },
    )

    override suspend fun fetchApproval(code: String): WatchLinkApprovalResult = suspendRunCatching {
        remoteDataSource.fetchApproval(WatchLinkApproveRequestDto(code)).deviceName
    }.fold(
        onSuccess = WatchLinkApprovalResult::Approved,
        onFailure = { throwable ->
            val failure = failureMapper.toApprovalFailure(throwable)
            if (failure == WatchLinkApprovalFailure.UNAVAILABLE) {
                logger.e(throwable) { "Could not approve the watch" }
            }
            WatchLinkApprovalResult.Refused(failure)
        },
    )

    private fun WatchLinkStartResponseDto.toDomain(): WatchLinkModel = WatchLinkModel(
        code = code,
        pollToken = pollToken,
        expiresIn = expiresInSeconds.seconds,
        pollInterval = pollIntervalSeconds.seconds,
    )

    private fun WatchLinkExchangeResponseDto.toDomain(): WatchLinkPollResult = if (tokenHash == null) {
        WatchLinkPollResult.Pending
    } else {
        WatchLinkPollResult.Approved(tokenHash)
    }

    private companion object {
        const val LOG_TAG = "WatchLink"
    }
}
