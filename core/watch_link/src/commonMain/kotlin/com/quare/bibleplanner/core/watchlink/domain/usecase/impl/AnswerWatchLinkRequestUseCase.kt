package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.user.domain.BackgroundSession
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneAnswerModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply
import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerWatchLinkRequest
import com.quare.bibleplanner.core.watchlink.domain.usecase.ApproveWatchLink

internal class AnswerWatchLinkRequestUseCase(
    private val isSignedOut: IsSignedOut,
    private val backgroundSession: BackgroundSession,
    private val approveWatchLink: ApproveWatchLink,
) : AnswerWatchLinkRequest {
    override suspend fun invoke(code: String): WatchLinkPhoneAnswerModel = when {
        isSignedOut() -> WatchLinkPhoneReply.SIGNED_OUT.toAnswer()
        !backgroundSession.prepare() -> WatchLinkPhoneReply.FAILED.toAnswer()
        else -> approveWatchLink(code).toAnswer()
    }

    private fun WatchLinkApprovalResult.toAnswer(): WatchLinkPhoneAnswerModel = when (this) {
        is WatchLinkApprovalResult.Approved -> WatchLinkPhoneAnswerModel(
            reply = WatchLinkPhoneReply.APPROVED,
            connectedWatchName = deviceName,
        )

        is WatchLinkApprovalResult.Refused -> failure.toReply().toAnswer()
    }

    private fun WatchLinkApprovalFailure.toReply(): WatchLinkPhoneReply =
        if (this == WatchLinkApprovalFailure.ACCOUNT_WITHOUT_EMAIL) {
            WatchLinkPhoneReply.ACCOUNT_WITHOUT_EMAIL
        } else {
            WatchLinkPhoneReply.FAILED
        }

    private fun WatchLinkPhoneReply.toAnswer(): WatchLinkPhoneAnswerModel = WatchLinkPhoneAnswerModel(
        reply = this,
        connectedWatchName = null,
    )
}
