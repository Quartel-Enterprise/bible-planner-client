package com.quare.bibleplanner.feature.chat.domain.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

sealed interface ChatSendFailureModel {
    data object Generic : ChatSendFailureModel

    data class Connection(
        val cause: ConnectionFailureCause,
    ) : ChatSendFailureModel

    data object LimitReached : ChatSendFailureModel

    data object ConversationGone : ChatSendFailureModel

    data class RateLimited(
        val retryAfterSeconds: Int,
    ) : ChatSendFailureModel
}
