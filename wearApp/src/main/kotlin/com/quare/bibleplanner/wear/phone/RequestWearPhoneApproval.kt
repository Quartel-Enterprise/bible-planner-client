package com.quare.bibleplanner.wear.phone

import android.content.Context
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.model.PhoneApprovalResult
import com.quare.bibleplanner.core.watch.domain.usecase.RequestPhoneApproval
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply
import com.quare.bibleplanner.core.watchlink.domain.model.WatchPhoneChannel
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class RequestWearPhoneApproval(
    private val context: Context,
) : RequestPhoneApproval {
    // Why: the phone may have to start the app and renew its session before it answers.
    private val replyTimeout: Duration = 30.seconds

    // Why: a failure to look for the phone means the phone went away or the watch has no Data Layer, and the typed code solves both.
    override suspend fun invoke(code: String): PhoneApprovalResult = suspendRunCatching {
        withTimeoutOrNull(replyTimeout) { requestApproval(code) } ?: PhoneApprovalResult.FAILED
    }.getOrDefault(PhoneApprovalResult.PHONE_OUT_OF_REACH)

    private suspend fun requestApproval(code: String): PhoneApprovalResult {
        val phone = findPhone() ?: return resolveMissingPhone()
        // Why: the phone may have approved the code before its answer got lost, so this isn't a phone out of reach.
        val reply = suspendRunCatching {
            Wearable
                .getMessageClient(context)
                .sendRequest(phone.id, WatchPhoneChannel.APPROVE_PATH, code.encodeToByteArray())
                .await()
                .decodeToString()
        }.getOrNull()
        return when (WatchLinkPhoneReply.entries.find { entry -> entry.name == reply }) {
            WatchLinkPhoneReply.APPROVED -> PhoneApprovalResult.APPROVED
            WatchLinkPhoneReply.SIGNED_OUT -> PhoneApprovalResult.PHONE_SIGNED_OUT
            WatchLinkPhoneReply.ACCOUNT_WITHOUT_EMAIL -> PhoneApprovalResult.ACCOUNT_WITHOUT_EMAIL
            WatchLinkPhoneReply.FAILED, null -> PhoneApprovalResult.FAILED
        }
    }

    private suspend fun findPhone(): Node? {
        val nodes = Wearable
            .getCapabilityClient(context)
            .getCapability(WatchPhoneChannel.PHONE_APP_CAPABILITY, CapabilityClient.FILTER_REACHABLE)
            .await()
            .nodes
        return nodes.find { node -> node.isNearby } ?: nodes.firstOrNull()
    }

    private suspend fun resolveMissingPhone(): PhoneApprovalResult {
        val connectedNodes = Wearable
            .getNodeClient(context)
            .connectedNodes
            .await()
        return if (connectedNodes.isEmpty()) {
            PhoneApprovalResult.PHONE_OUT_OF_REACH
        } else {
            PhoneApprovalResult.APP_MISSING
        }
    }
}
