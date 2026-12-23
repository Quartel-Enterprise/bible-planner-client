package com.quare.bibleplanner.watch.phone

import com.quare.bibleplanner.core.watch.domain.model.PhoneApprovalResult
import com.quare.bibleplanner.core.watch.domain.usecase.RequestPhoneApproval
import com.quare.bibleplanner.core.watchlink.domain.model.PairedAppleWatchMessage
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class RequestIphoneApproval(
    private val pairedIphone: PairedIphone,
) : RequestPhoneApproval {
    // Why: the iPhone may have to start the app and renew its session before it answers.
    private val replyTimeout: Duration = 30.seconds

    override suspend fun invoke(code: String): PhoneApprovalResult = withTimeoutOrNull(replyTimeout) {
        pairedIphone.fetchAnswer(mapOf(PairedAppleWatchMessage.CODE_KEY to code)).toApprovalResult()
    } ?: PhoneApprovalResult.FAILED

    private fun PairedIphoneAnswer.toApprovalResult(): PhoneApprovalResult = when (this) {
        PairedIphoneAnswer.OutOfReach -> PhoneApprovalResult.PHONE_OUT_OF_REACH
        PairedIphoneAnswer.AppMissing -> PhoneApprovalResult.APP_MISSING
        PairedIphoneAnswer.Failed -> PhoneApprovalResult.FAILED
        is PairedIphoneAnswer.Received -> toApprovalResult()
    }

    // Why: an app older than this feature answers nothing it can be read from, which counts as a failure.
    private fun PairedIphoneAnswer.Received.toApprovalResult(): PhoneApprovalResult {
        val replyName = message[PairedAppleWatchMessage.REPLY_KEY]
        return when (WatchLinkPhoneReply.entries.find { reply -> reply.name == replyName }) {
            WatchLinkPhoneReply.APPROVED -> PhoneApprovalResult.APPROVED
            WatchLinkPhoneReply.SIGNED_OUT -> PhoneApprovalResult.PHONE_SIGNED_OUT
            WatchLinkPhoneReply.ACCOUNT_WITHOUT_EMAIL -> PhoneApprovalResult.ACCOUNT_WITHOUT_EMAIL
            WatchLinkPhoneReply.FAILED, null -> PhoneApprovalResult.FAILED
        }
    }
}
