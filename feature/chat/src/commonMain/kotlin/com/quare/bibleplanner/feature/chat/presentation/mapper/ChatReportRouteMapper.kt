package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.model.route.ReportAiContentNavRoute
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState

internal fun ChatUiState.toReportRouteOrNull(messageId: String): ReportAiContentNavRoute? = messages
    .firstOrNull { message -> message.id == messageId && message.canBeReported && !message.isReported }
    ?.let { message ->
        ReportAiContentNavRoute(
            source = AiContentSource.CHAT,
            reference = contextLabel,
            content = message.text,
        )
    }
