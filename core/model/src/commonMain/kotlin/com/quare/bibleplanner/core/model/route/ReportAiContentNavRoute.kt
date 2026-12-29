package com.quare.bibleplanner.core.model.route

import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import kotlinx.serialization.Serializable

@Serializable
data class ReportAiContentNavRoute(
    val source: AiContentSource,
    // Why: the reading the text is about ("Genesis 1-3"); null for a chat about none.
    val reference: String?,
    val content: String,
) : NavRoute
