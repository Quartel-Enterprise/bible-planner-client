package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.feature.chat.domain.model.ChatQuotaModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.feature.chat.presentation.model.ChatQuotaUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState

internal fun ChatUiState.applyQuota(quota: ChatQuotaModel?): ChatUiState = copy(
    quota = quota
        ?.takeIf { !it.isPro }
        ?.let { ChatQuotaUiModel(it.remainingFree) },
    inputMode = when {
        quota?.isExhausted == true -> ChatInputMode.LOCKED
        inputMode == ChatInputMode.COOLDOWN -> ChatInputMode.COOLDOWN
        else -> ChatInputMode.ENABLED
    },
)
